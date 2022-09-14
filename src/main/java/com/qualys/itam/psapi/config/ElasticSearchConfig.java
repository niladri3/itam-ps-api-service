package com.qualys.itam.psapi.config;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.config.EntityConfig;
import com.qualys.elasticsearch.config.EntityOneToMany;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.datastore.cassandra.exception.ITAMDatabaseException;
import com.qualys.itam.datastore.elasticsearch.config.ElasticSearchConfiguration;
import com.qualys.itam.psapi.exception.RetriableException;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.ssl.SSLContexts;
import org.apache.http.ssl.TrustStrategy;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.client.support.BasicAuthorizationInterceptor;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.ExceptionClassifierRetryPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.net.ssl.SSLContext;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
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

    @Value("${elasticsearch.traffic.index.prefix.v2:itam-traffic-*-v2}")
    private String esTrafficIndexNamePrefixV2;

    @Value("${elasticsearch.traffic.type.v2:traffic}")
    private String esTrafficTypeV2;

    @Value("${elasticsearch.traffic.static.index.name.v2:itam-traffic-static-idx}")
    private String esTrafficStaticIndexNameV2;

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

    @Getter
    @Value("${itam.disable.tag.scoping:false}")
    private boolean disableTagScoping;

    @Getter
    @Value("${itam.cache.scoped.tags.ttl:21600}")
    private int scopedTagsTtl;

    @Getter
    @Value("${ps.api.customer.migration.status.ttl:15768000}")
    private int customerMigrationStatusTtl;

    @Getter
    @Value("${ps.api.customer.migration.thread.count:5}")
    private int customerMigrationThreadCount;

    @Getter
    @Value("${ps.api.portal.endpoint.getScopedTags:portal-backoffice/rest/user/getScopedTags/'}")
    private String getScopedTagsAPI;

    @Getter
    @Value("${ps.api.portal.endpoint.create_system_tag}")
    private String portalBoSysTagCreationEndpoint;

    @Getter
    @Value("${itamps-portal-bo-user:na}")
    private String portalBOUserName;

    @Getter
    @Value("${itamps-portal-bo-password:na}")
    private String password;
    @Getter
    @Value("${itam.ps.es.delete.traffic.index.startingDays:10}")
    private Integer startingDay;
    @Getter
    @Value("${itam.ps.es.delete.traffic.index.daysToLookBack:5}")
    private Integer daysToLookBack;
    @Getter
    @Value("${itam.ps.es.delete.traffic.index.cron:0 0 0 * * ?}")
    private String esTrafficIndexDeletionCronExp;

    @Value("${elasticsearch.freeSearchToken:all_fields}")
    protected String freeSearchToken;

    @Value("${ps.api.es.contextTimeOut:80000}")
    private Long scrollContextTimeOut;

    @Value("${ps.api.customer.migration.cass.batch.size:1000}")
    private long cassBatchSize;

    @Value("${ps.api.countdown.latch.timeout:3600}")
    private Integer countdownLatchTimeout;

    @Value("${elasticsearch.asset.scrollFetchCount:9000}")
    private Integer esQueryScrollSize;

    @Value("${ps.api.customer.migration.openPortThreshold:1000}")
    private Integer openPortThreshold;

    @Value("${ps.api.customer.migration.interfacesThreshold:10}")
    private Integer interfacesThreshold;

    @Value("${elasticsearch.query.startdate:}")
    private String startDate;

    @Value("${elasticsearch.query.enddate:}")
    private String endDate;

    @Value("${elasticsearch.query.contexttime:3600}")
    private Long scrollContextOpenTime;

    @Value("${ps.api.customer.migration.failure.threshold:2}")
    private Long failurePercentThreshold;



    public static final String TAG_ES_TYPE = "tag";
    public static final String TAG_CUSTOMERUUID_FIELD = "customerUuid";
    private static final String TAG_ES_INDEX = "itam-tag-idx1-v1";
    private static final String TRAFFIC_ES_TYPE = "pstraffic";
    private static final String TRAFFIC_ES_TYPE_V2 = "traffic";

    private HashMap<String, IndexSearchKey> indexKeyMap = new HashMap<>();

    private Map<String, String> artifacts = new LinkedHashMap<>();

    public String getIndexNameForType(String mappingType) {
        return artifacts.get(mappingType);
    }


    @PostConstruct
    public void initializeIndexKeyMap() {
        indexKeyMap.put(esIndexDocumentType, IndexSearchKey.ofIndex(esIndexName, esIndexDocumentType,esIndexDocumentType));

        indexKeyMap.put(TAG_ES_TYPE, IndexSearchKey.ofIndex (TAG_ES_INDEX, TAG_ES_TYPE, TAG_ES_TYPE));

        //Index for traffic version 2
        indexKeyMap.put(TRAFFIC_ES_TYPE_V2, IndexSearchKey.ofIndex(esTrafficStaticIndexNameV2, TRAFFIC_ES_TYPE_V2,TRAFFIC_ES_TYPE_V2));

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


    public QQLParserContext qqlParserContext(String enityType) {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("INDEX_ENTITY_MAPPING", ImmutableMap.copyOf(indexKeyMap));
        ctx.put("platform.entityClass", enityType);
        //  ctx.put("ignoreNesting", Boolean.valueOf(true));
        return new QQLParserContext(ctx);

    }

    @Bean
    public ElasticSearchFactory elasticSearchFactory() throws  ITAMDatabaseException {
        log.info("Initializing Elasticsearch factory");
        Client client = this.client();
        ElasticSearchFactory.ElasticSearchFactoryBuilder builder = ElasticSearchFactory.builder();
        builder.client(client);
        Map<String, IndexSearchKey> indexKeyMap = new HashMap<>();
        List<EntityConfig> configList = new ArrayList<>();
        EntityConfig reconAssetIndex = new EntityConfig(esIndexDocumentType);
        reconAssetIndex.setDefaultSearchField(freeSearchToken);
        EntityConfig tagindex = new EntityConfig(TAG_ES_TYPE);

        reconAssetIndex.addEntityOneToMany(new EntityOneToMany.EntityOneToManyBuilder().oneToMany("tagIds").to(TAG_ES_TYPE).build());
        configList.add(reconAssetIndex);
        configList.add(tagindex);

        configList.add(new EntityConfig(TRAFFIC_ES_TYPE_V2));

        builder.configList(configList);
        ElasticSearchFactory esFactory = builder.build();
        log.info("Elasticsearch factory initialized");
        return esFactory;
    }


    @Bean
    public RestTemplate restTemplate() throws KeyStoreException, NoSuchAlgorithmException, KeyManagementException {
        TrustStrategy acceptingTrustStrategy = new TrustStrategy() {
            @Override
            public boolean isTrusted(X509Certificate[] x509Certificates, String s) throws CertificateException {
                return true;
            }
        };
        SSLContext sslContext = SSLContexts.custom().loadTrustMaterial(null, acceptingTrustStrategy).build();
        SSLConnectionSocketFactory csf = new SSLConnectionSocketFactory(sslContext, new NoopHostnameVerifier());
        CloseableHttpClient httpClient = HttpClients.custom().setSSLSocketFactory(csf).build();
        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory();
        requestFactory.setHttpClient(httpClient);
        RestTemplate restTemplate = new RestTemplate(requestFactory);
        restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(this.portalBOUserName, this.password));
        restTemplate.setMessageConverters(Arrays.asList(new MappingJackson2HttpMessageConverter()));
        return restTemplate;
    }

    @Bean("ObjectMapperNonNull")
    public ObjectMapper getObjectMapperNonNull(){
        ObjectMapper mapper= new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        return  mapper;
    }


    public IndexSearchKey getIndexKeyFromType(String type) {
        return indexKeyMap.get(type);
    }

}

