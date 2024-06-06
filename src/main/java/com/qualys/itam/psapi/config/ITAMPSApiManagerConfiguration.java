package com.qualys.itam.psapi.config;


import com.datastax.driver.core.Cluster;
import com.datastax.driver.core.HostDistance;
import com.datastax.driver.core.PlainTextAuthProvider;
import com.datastax.driver.core.PoolingOptions;
import com.datastax.driver.core.QueryLogger;
import com.datastax.driver.core.Session;
import com.datastax.driver.core.SocketOptions;
import com.datastax.driver.core.policies.LoggingRetryPolicy;
import com.datastax.driver.core.policies.RetryPolicy;
import com.datastax.driver.extras.codecs.enums.EnumNameCodec;
import com.datastax.driver.mapping.MappingManager;
import com.qualys.itam.ps.common.schema.datastax.enums.EntityType;
import com.qualys.itam.ps.common.schema.datastax.enums.JobStatus;
import com.qualys.itam.ps.common.schema.datastax.enums.Level;
import com.qualys.itam.ps.common.schema.datastax.enums.MappingType;
import com.qualys.itam.ps.common.schema.datastax.enums.OSMappingType;
import com.qualys.itam.ps.common.schema.datastax.enums.PCapStatus;
import com.qualys.itam.ps.common.schema.datastax.enums.ScannerState;
import com.qualys.itam.ps.common.schema.dto.udt.AssetAttribute;
import com.qualys.itam.ps.datastore.config.cassandra.policy.ITAMRetryPolicy;
import com.qualys.itam.ps.datastore.healthcheck.CasHealthCheckOperation;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


@Component
@Slf4j
public class ITAMPSApiManagerConfiguration {

    @Value("${cassandra.host:na}")
    protected String cassandraHost;

    @Value("${cassandra.cluster.name:na}")
    protected String clusterName;

    @Value("${cassandra.cluster.defaultFetchSize:500}")
    protected Integer defaultFetchSize;

    @Value("${cassandra.cluster.pooling.maxQueueSize:10000}")
    protected int maxQueueSize;

    @Value("${cassandra.cluster.pooling.host.local.minConnections:5}")
    protected int minConnectionsPerLocalHost;

    @Value("${cassandra.cluster.pooling.host.local.maxConnections:10}")
    protected int maxConnectionsPerLocalHost;

    @Value("${cassandra.cluster.pooling.host.local.maxRequests:1024}")
    protected int maxRequestsPerLocalConnection;

    @Value("${cassandra.cluster.pooling.host.remote.minConnections:2}")
    protected int minConnectionsPerRemoteHost;

    @Value("${cassandra.cluster.pooling.host.remote.maxConnections:5}")
    protected int maxConnectionsPerRemoteHost;

    @Value("${cassandra.cluster.pooling.host.remote.maxRequests:256}")
    protected int maxRequestsPerRemoteConnection;

    @Value("${cassandra.cluster.pooling.timeout:15000}")
    protected int poolTimeout;

    @Value("${cassandra.cluster.connectTimeout:100000}")
    protected int connectTimeout;

    @Value("${cassandra.cluster.readTimeout:20000}")
    protected int readTimeout;

    @Getter
    @Value("${cassandra.cluster.keyspace.readConsistency:LOCAL_QUORUM}")
    protected String readConsistency;

    @Getter
    @Value("${cassandra.cluster.keyspace.writeConsistency:LOCAL_QUORUM}")
    protected String writeConsistency;

    @Getter
    @Value("${cassandra.cluster.keyspace.default:na}")
    protected String keyspace;

    @Value("${itamps-database-dml-username:na}")
    protected String userName;

    @Value("${itamps-database-dml-password:na}")
    protected String password;

    @Value("${cassandra.forceSchemaCreation:false}")
    protected boolean forceSchemaCreation;

    @Value("${cassandra.validateSchema:false}")
    protected boolean validateSchema;

    @Value("${cassandra.cluster.retries.readTimeout:3}")
    protected int readTimeoutRetryCount;

    @Value("${cassandra.cluster.port:50126}")
    protected int port;

    @Value("${cassandra.cluster.retries.writeTimeout:3}")
    protected int writeTimeoutRetryCount;

    @Value("${cassandra.cluster.retries.unavailable:3}")
    protected int unavailableRetryCount;

    @Value("${cassandra.cluster.retries.logging:true}")
    protected boolean retryLogging;

    @Value("${cassandra.cluster.callback.executor.pool:0}")
    protected int executorPool;

    @Value("${cassandra.cluster.connection.log:0}")
    protected int enableConnectionLog;

    @Value("${cassandra.cluster.query.log:0}")
    protected int enableQueryLogger;

    @Value("${cassandra.cluster.query.slow.threshold:3000}")
    protected int slowQueryThreshold;

    protected Executor callbackExecutor;

    @Autowired
    PlainTextAuthProvider authProvider;
    @Getter
    private Session session;
    @Getter
    private MappingManager mappingManager;
    @Bean
    public PlainTextAuthProvider generateAuthProvider() {
        if (authProvider == null) {
            authProvider = new PlainTextAuthProvider(userName, password);
            log.warn("No bean of type PlainTextAuthProvider found, creating new one with default creds");
        }
        return authProvider;
    }


    @Bean
    public Cluster getCluster() {
        if ("na".equals(this.clusterName)) {
            log.error("Cassandra cluster name is not specified correctly");
            return null;
        }
        Cluster cluster;
        try {
            RetryPolicy retryPolicy = getRetryPolicy();
            PoolingOptions poolingOptions = new PoolingOptions();
            poolingOptions.setCoreConnectionsPerHost(HostDistance.LOCAL, minConnectionsPerLocalHost);
            poolingOptions.setMaxConnectionsPerHost(HostDistance.LOCAL, maxConnectionsPerLocalHost);
            poolingOptions.setMaxRequestsPerConnection(HostDistance.LOCAL, maxRequestsPerLocalConnection);
            poolingOptions.setCoreConnectionsPerHost(HostDistance.REMOTE, minConnectionsPerRemoteHost);
            poolingOptions.setMaxConnectionsPerHost(HostDistance.REMOTE, maxConnectionsPerRemoteHost);
            poolingOptions.setMaxRequestsPerConnection(HostDistance.REMOTE, maxRequestsPerRemoteConnection);
            poolingOptions.setMaxQueueSize(maxQueueSize);
            poolingOptions.setPoolTimeoutMillis(poolTimeout);
            //PlainTextAuthProvider authProvider = new PlainTextAuthProvider(userName, password);
            cluster = Cluster.builder()
                    .addContactPointsWithPorts(getIpAddressList())
                    .withClusterName(clusterName)
                    .withAuthProvider(authProvider)
                    .withPoolingOptions(poolingOptions)
                    .withRetryPolicy(retryPolicy)
                    .withPort(port)
                    .withoutJMXReporting()
                    .withSocketOptions(new SocketOptions().setConnectTimeoutMillis(connectTimeout).setReadTimeoutMillis(readTimeout))
                    .build();
            log.info("Cassandra cluster initialized");
            cluster.getConfiguration().getCodecRegistry().register((new EnumNameCodec<Level>(Level.class)));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<PCapStatus>(PCapStatus.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<MappingType>(MappingType.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<OSMappingType>(OSMappingType.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<JobStatus>(JobStatus.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<ScannerState>(ScannerState.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<AssetAttribute>(AssetAttribute.class));
            cluster.getConfiguration().getCodecRegistry().register(new EnumNameCodec<EntityType>(EntityType.class));
//            cluster.getConfiguration().getCodecRegistry().codecFor(TypeCodec.class);
            if (enableQueryLogger==1) {
                QueryLogger queryLogger = QueryLogger.builder()
                        .withConstantThreshold(slowQueryThreshold)
                        .withMaxQueryStringLength(20000)
                        .build();
                cluster.register(queryLogger);
            }
            if (enableConnectionLog == 1) {
                ScheduledExecutorService scheduled =
                        Executors.newScheduledThreadPool(1);

                scheduled.scheduleAtFixedRate(() -> {
                    StringBuilder message = CasHealthCheckOperation.getConnectionState(session);
                    log.info(message.toString());
                }, 5, 60, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            log.error("Error while initializing Cassandra cluster", e);
            throw e;
        }
        return cluster;
    }
    @Bean("CassandraSession")
    public Session createCassandraSession(Cluster cluster){
        session=cluster.connect(keyspace);
        return session;
    }
    @Bean
    public MappingManager mappingManager(Session session){
        mappingManager=new MappingManager(session);
        return mappingManager;
    }

    protected List<InetSocketAddress> getIpAddressList() {
        List<InetSocketAddress> cassandraHosts = new ArrayList<>();
        for (String host : cassandraHost.split(",")) {
            log.info("Connecting to : [{}]", host);
            InetSocketAddress socketAddress = new InetSocketAddress(host.split(":")[0],
                    Integer.valueOf(host.split(":")[1]));
            cassandraHosts.add(socketAddress);
        }
        return cassandraHosts;
    }

    protected RetryPolicy getRetryPolicy() {
        RetryPolicy policy = new ITAMRetryPolicy(readTimeoutRetryCount, writeTimeoutRetryCount, unavailableRetryCount);
        if (retryLogging)
            return new LoggingRetryPolicy(policy);
        else
            return policy;
    }

    public Executor getCallbackExecutor() {
        if (callbackExecutor == null) {
            if (executorPool <= 0)
                callbackExecutor = Executors.newFixedThreadPool(1);
            else
                callbackExecutor = Executors.newFixedThreadPool(executorPool);
        }
        return callbackExecutor;
    }


}