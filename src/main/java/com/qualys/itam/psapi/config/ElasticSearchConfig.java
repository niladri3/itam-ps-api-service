package com.qualys.itam.psapi.config;

//import com.esotericsoftware.minlog.Log;

import com.google.common.base.Optional;
import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.config.EntityConfig;
import com.qualys.elasticsearch.config.IndexKey;
import com.qualys.elasticsearch.config.IndexOneToMany;
import com.qualys.elasticsearch.config.KeyResolvers;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.datastore.cassandra.exception.ITAMDatabaseException;
import com.qualys.itam.datastore.elasticsearch.config.ElasticSearchConfiguration;
import com.qualys.itam.psapi.elasticsearch.code.ElasticSearchErrorCode;
import com.qualys.itam.psapi.elasticsearch.exception.ElasticsearchConfigurationException;
import com.qualys.itam.psapi.exception.RetriableException;
import com.qualys.itam.psapi.service.Constants;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.elasticsearch.client.Client;
import org.elasticsearch.client.transport.TransportClient;
import org.elasticsearch.common.inject.Singleton;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.common.transport.InetSocketTransportAddress;
import org.elasticsearch.transport.client.PreBuiltTransportClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.ExceptionClassifierRetryPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.*;

@Data
@Configuration
@Slf4j
public class ElasticSearchConfig extends ElasticSearchConfiguration {

    @Value("${elasticsearch.page.offset.multiplier:100}")
    private Integer pageOffsetMultiplier;

    @Value("${elasticsearch.hosts}")
    private String elasticsearchHosts;

    @Value("${elasticsearch.port}")
    private String elasticsearchHttpPort;

    @Value("${elasticsearch.client.transport.ping_timeout}")
    private String transportPingTimeout;

    @Value("${elasticsearch.client.transport.nodes_sampler_interval}")
    private String transportNodeSamplerInterval;

    @Value("${spring-retry.noOfRetries}")
    private int noOfRetries;

    @Value("${spring-retry.backoffIntervalMultiplier}")
    private int backoffIntervalMultiplier;

    @Value("${spring-retry.backoffInitialInterval}")
    private int backoffInitialInterval;

    @Value("${spring-retry.backoffMaxInterval}")
    private int backoffMaxInterval;

    @Value("${elasticsearch.traffic.index.prefix:itam-ps-traffic}")
    private String esTrafficIndexNamePrefix;

    @Value("${elasticsearch.traffic.type:pstraffic}")
    private String esTrafficType;

    @Value("${elasticsearch.traffic.static.index.name}")
    private String esTrafficStaticIndexName;

    @Value("${elasticsearch.asset.index.prefix}")
    private String esPSAssetIndexNamePrefix;

    @Value("${elasticsearch.asset.static.index.name}")
    private String esPSAssetStaticIndexName;

    @Value("${elasticsearch.asset.type}")
    private String esPSAssetDocumentType;

    @Value("${elasticsearch.aggregation.termsMaxSize.groupByListPage:50000}")
    private Integer groupByListPageTermsMaxSize;

    @Value("${elasticsearch.aggregation.termsMaxSize.assetLeftFilter:1000}")
    private Integer assetLeftFilterTermsMaxSize;

    @Value("${elasticsearch.aggregation.termsMaxSize.topGraph:1000}")
    private Integer topGraphTermsMaxSize;

    @Value("${elasticsearch.aggregation.termsMaxSize.default:10000}")
    private Integer defaultTermsMaxSize;

    @Value("${elasticsearch.cluster.name}")
    protected String elasticsearchClusterName;

    public static final String TAG_ES_TYPE = "tag";
    public static final String TAG_CUSTOMERUUID_FIELD = "customerUuid";
    private static final String TAG_ES_INDEX = "itam-tag-idx1-v1";
    private static final String TRAFFIC_ES_TYPE = "pstraffic";

    private HashMap<String, IndexKey> indexKeyMap = new HashMap<>();

    private Map<String, String> artifacts = new LinkedHashMap<>();

    public String getIndexNameForType(String mappingType) {
        return artifacts.get(mappingType);
    }


    @PostConstruct
    public void initializeIndexKeyMap() {
        indexKeyMap.put(esIndexDocumentType, IndexKey.of(esIndexName, esIndexDocumentType, Optional.absent(), esIndexName, esIndexName));

        indexKeyMap.put(TAG_ES_TYPE, IndexKey.of(TAG_ES_INDEX, TAG_ES_TYPE, Optional.absent(), TAG_ES_INDEX, TAG_ES_INDEX));

        indexKeyMap.put(TRAFFIC_ES_TYPE, IndexKey.of(esTrafficStaticIndexName, TRAFFIC_ES_TYPE, Optional.absent(), esTrafficStaticIndexName, esTrafficStaticIndexName));

    }

/*

    @Bean
    @Primary
    @Singleton
    public Client client() {
        if (elasticsearchClusterName == null) {
            log.error("Error while elasticsearch client bootstrap failed.Cluster name not available.");
            // TODO : Revisit : Should it be ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION?
            throw new ElasticsearchConfigurationException(ElasticSearchErrorCode.ELASTIC_CONFIGURATION_EXCEPTION, "Unable to connect to elasticsearch servers using http port " + elasticsearchHttpPort);
        }

        Settings.Builder settingsBuilder = Settings.builder();
        settingsBuilder.put("cluster.name", elasticsearchClusterName);
        settingsBuilder.put("client.transport.ping_timeout", transportPingTimeout);
        settingsBuilder.put("client.transport.nodes_sampler_interval", transportNodeSamplerInterval);
        TransportClient client = new PreBuiltTransportClient(settingsBuilder.build());

        for (String host : elasticsearchHosts.split(",")) {
            String[] pairs = host.split(":");
            int port = pairs.length == 2 ? Integer.valueOf(pairs[1]) : 9300;
            try {
                client.addTransportAddress(new InetSocketTransportAddress(InetAddress.getByName(pairs[0]), port));
            } catch (UnknownHostException e) {
                throw new ElasticsearchConfigurationException(ElasticSearchErrorCode.ELASTIC_CONFIGURATION_EXCEPTION,
                        "Error in connecting to Elasticsearch " + host, e);
            }
        }

        return client;
    }
*/

    @Bean(name = "elasticRetryTemplate")
    public RetryTemplate retryTemplate() {
        RetryTemplate template = new RetryTemplate();

        ExponentialBackOffPolicy exponentialBackOffPolicy = new ExponentialBackOffPolicy();
        exponentialBackOffPolicy.setMultiplier(backoffIntervalMultiplier);
        exponentialBackOffPolicy.setMaxInterval(backoffMaxInterval);
        exponentialBackOffPolicy.setInitialInterval(backoffInitialInterval);

        template.setBackOffPolicy(exponentialBackOffPolicy);

        //Simple retryPolicy
        Map<Class<? extends Throwable>, RetryPolicy> policyMap = new HashMap<>();
        SimpleRetryPolicy simpleRetryPolicy = new SimpleRetryPolicy();
        simpleRetryPolicy.setMaxAttempts(noOfRetries);
        policyMap.put(RetriableException.class, simpleRetryPolicy);

        ExceptionClassifierRetryPolicy retryPolicy = new ExceptionClassifierRetryPolicy();
        retryPolicy.setPolicyMap(policyMap);
        template.setRetryPolicy(retryPolicy);

        return template;
    }

    /*@Bean
    public ElasticSearchFactory elasticSearchFactory() {
        Client client = client();
        ElasticSearchFactory.ElasticSearchFactoryBuilder builder = ElasticSearchFactory.builder();
        builder.client(client);
        KeyResolvers keyResolvers = new KeyResolvers();
        keyResolvers.addKeyResolver(esPSAssetStaticIndexName, Pair.of(esPSAssetStaticIndexName, esPSAssetDocumentType));
        keyResolvers.addKeyResolver(esTrafficStaticIndexName, Pair.of(esTrafficStaticIndexName, Constants.TRAFFIC_ES_TYPE));
        builder.keyResolvers(keyResolvers);
        ElasticSearchFactory esFactory = builder.build();
        return esFactory;
    }*/

    public QQLParserContext qqlParserContext(String enityType) {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("INDEX_ENTITY_MAPPING", ImmutableMap.copyOf(indexKeyMap));
        ctx.put("platform.entityClass", enityType);
        //  ctx.put("ignoreNesting", Boolean.valueOf(true));
        return new QQLParserContext(ctx);

    }

    @Bean
    public ElasticSearchFactory elasticSearchFactory() throws ITAMDatabaseException {
        log.info("Initializing Elasticsearch factory");
        Client client = this.client();
        ElasticSearchFactory.ElasticSearchFactoryBuilder builder = ElasticSearchFactory.builder();
        builder.client(client);
        Map<String, IndexKey> indexKeyMap = new HashMap<>();
        List<EntityConfig> configList = new ArrayList<>();
        EntityConfig reconAssetIndex = new EntityConfig(esIndexDocumentType);
        EntityConfig tagindex = new EntityConfig(TAG_ES_TYPE);

        reconAssetIndex.addEntityOneToMany(new IndexOneToMany.IndexOneToManyBuilder().oneToMany("tagIds").to(TAG_ES_TYPE).build());
        configList.add(reconAssetIndex);
        configList.add(tagindex);

        configList.add(new EntityConfig(TRAFFIC_ES_TYPE));

        /*configList.add(new EntityConfig(SWMAPPING_ES_TYPE));
        configList.add(new EntityConfig(HWMAPPING_ES_TYPE));
        configList.add(new EntityConfig(OSMAPPING_ES_TYPE));*/


        builder.configList(configList);
        ElasticSearchFactory esFactory = builder.build();
        log.info("Elasticsearch factory initialized");
        return esFactory;
    }

    public IndexKey getIndexKeyFromType(String type) {
        return indexKeyMap.get(type);
    }

}

