package com.qualys.itam.psapi.elasticsearch.service;

import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchAggregationRequest;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.aggregations.AbstractAggregationBuilder;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public interface ElasticSearchAggregationService {
    List<GenericGroupByIdResponseEntry> query(ElasticSearchAggregationRequest elasticSearchRequest, String type, String... indices);
    List<AbstractAggregationBuilder> buildAggregations(ElasticSearchAggregationRequest elasticSearchRequest, IndexSearchKey indexName);
    List<GenericGroupByIdResponseEntry> readAggregationResult(ElasticSearchAggregationRequest elasticSearchRequest, SearchResponse response);
    default TermsAggregationBuilder getMultiFieldTermsAggregationBuilder(String aggName, String scriptString) {
        TermsAggregationBuilder terms = AggregationBuilders
                .terms(aggName);
        Script script = new Script(scriptString);
        terms.script(script);
        return terms;
    }

}
