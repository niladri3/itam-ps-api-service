package com.qualys.itam.psapi.config;

//import com.esotericsoftware.minlog.Log;
import com.qualys.elasticsearch.config.KeyResolvers;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.datastore.elasticsearch.config.ElasticSearchConfiguration;
import com.qualys.itam.psapi.elasticsearch.code.ElasticSearchErrorCode;
import com.qualys.itam.psapi.elasticsearch.exception.ElasticsearchConfigurationException;
import com.qualys.itam.psapi.exception.RetriableException;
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
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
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

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@Configuration
@ComponentScan("com.qualys")
@ConfigurationProperties(prefix = "elasticsearch")
@EnableConfigurationProperties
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

    @Value("${elasticsearch.index.name}")
    private String esIndexName;

    @Value("${elasticsearch.index.type}")
    private String esIndexDocumentType;


    //private Map<String, String> artifacts = new LinkedHashMap<>();

    //public String getIndexNameForType(String mappingType) {
        //return artifacts.get(mappingType);
    //}

    //private static final String SWMAPPING_ES_TYPE = "swmapping";
    //private static final String HWMAPPING_ES_TYPE = "hwmapping";
    //private static final String OSMAPPING_ES_TYPE = "osmapping";

    @Bean
    @Primary
    @Singleton
    public Client client() {
        RestTemplate restTemplate = new RestTemplate();

        String elasticsearchClusterName = null;
        String elasticsearchHttpUrl = null;

        for (String host : elasticsearchHosts.split(",")) {
            try {
                String[] pairs = host.split(":");
                elasticsearchHttpUrl = "http://" + pairs[0] + ":" + elasticsearchHttpPort;
                ResponseEntity elasticServerResponse = restTemplate.exchange(elasticsearchHttpUrl, HttpMethod.GET, null, Map.class);
                Map serverDetails = (Map) elasticServerResponse.getBody();
                elasticsearchClusterName = (String) serverDetails.get("cluster_name");

                break;
            } catch (Exception e) {
                // Just log the error and try next host.
                log.error("Error while connecting to host at [" + elasticsearchHttpUrl + "].", e);
            }
        }

        if (elasticsearchClusterName == null) {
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

    @Bean
    public ElasticSearchFactory elasticSearchFactory() {
        Client client = client();
        ElasticSearchFactory.ElasticSearchFactoryBuilder builder = ElasticSearchFactory.builder();
        builder.client(client);
        KeyResolvers keyResolvers = new KeyResolvers();
        keyResolvers.addKeyResolver(esIndexName, Pair.of(esIndexName, esIndexDocumentType));
        //keyResolvers.addKeyResolver(getIndexNameForType(SWMAPPING_ES_TYPE), Pair.of(getIndexNameForType(SWMAPPING_ES_TYPE), SWMAPPING_ES_TYPE));
        //keyResolvers.addKeyResolver(getIndexNameForType(HWMAPPING_ES_TYPE), Pair.of(getIndexNameForType(HWMAPPING_ES_TYPE), HWMAPPING_ES_TYPE));
        //keyResolvers.addKeyResolver(getIndexNameForType(OSMAPPING_ES_TYPE), Pair.of(getIndexNameForType(OSMAPPING_ES_TYPE), OSMAPPING_ES_TYPE));
        builder.keyResolvers(keyResolvers);
        ElasticSearchFactory esFactory = builder.build();


        return esFactory;
    }

}
