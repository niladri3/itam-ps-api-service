package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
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
            String indexName = esConfig.getEsIndexName();
            qqlInterpreter.parse(filter, ImmutableMap.of("platform.entityClass", indexName));
            return true;
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid filter:" + e.getMessage(), e);
        }
    }

}

