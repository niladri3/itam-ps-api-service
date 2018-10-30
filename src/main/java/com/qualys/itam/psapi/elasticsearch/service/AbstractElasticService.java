package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.SearchTokenMapping;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.qql.QqlInterpreter;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;


public class AbstractElasticService {

    @Autowired
    protected QqlInterpreter qqlInterpreter;

    @Autowired
    Client client;

    @Autowired
    RetryTemplate elasticRetryTemplate;

    static Map<String, Map<String, Object>> fieldMappings = new HashMap<>();

    @Autowired
    ElasticSearchConfig esConfig;

    @Autowired
    ElasticSearchFactory elasticSearchFactory;

    @Autowired
    private SearchTokenMapping searchTokenMappingConfig;

    /**
     * TODO : Move to ESService?
     *
     * @param filter
     * @return
     * @throws org.elasticsearch.ElasticsearchException
     */
    public boolean isValidQQLFilter(String filter) throws org.elasticsearch.ElasticsearchException {
        try {
            if (StringUtils.isEmpty(filter))
                return false;
            //qqlInterpreter.parse(filter);
            //qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", "itam-idx1-v2"));
            //qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", esIndexName));

            // TODO : This works only for asset index.
            // Obtain the index name
            String indexName = esConfig.getEsPSAssetStaticIndexName();
            qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", indexName));
            return true;
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid filter:" + e.getMessage(), e);
        }
    }


    public String replaceUserTokens(String query) {
        String updatedQuery = query;

        for (Map.Entry<String, String> searchTokenMapping : searchTokenMappingConfig.getSearchTokens().entrySet()) {
            updatedQuery = updatedQuery.replaceAll(searchTokenMapping.getKey() + "\\s*:(?!\\s*\\()", searchTokenMapping.getValue() + ":")
                    .replaceAll(searchTokenMapping.getKey() + " \\s*is null\\s*", searchTokenMapping.getValue() + " is null ");
        }
        return updatedQuery;
    }

    public String replaceTrafficSummaryTokens(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.trafficSummaryTokens.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ");
            }
        }
        return updatedQuery;
    }

    /**
     * Note : It is static
     * @param query
     * @return
     */
    public static String replaceOpenPortsSummaryTokens(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.openPortsSummaryTokens.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ");
            }
        }
        return updatedQuery;
    }

}

