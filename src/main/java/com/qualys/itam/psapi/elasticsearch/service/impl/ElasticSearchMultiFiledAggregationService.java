package com.qualys.itam.psapi.elasticsearch.service.impl;

import com.qualys.elasticsearch.ParsedQuery;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.schema.Field;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.constants.ElasticConstants;
import com.qualys.itam.psapi.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchAggregationRequest;
import com.qualys.itam.psapi.elasticsearch.service.AbstractElasticService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchAggregationService;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.search.aggregations.AbstractAggregationBuilder;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.sum.Sum;
import org.elasticsearch.search.aggregations.metrics.sum.SumAggregationBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
/*
 * created by sbihade on 03/2020
 * */
/*
 * This class is for multi field aggregation using inline script
 * */
@Service("ESMultiFieldAggs")
public class ElasticSearchMultiFiledAggregationService extends AbstractElasticService implements ElasticSearchAggregationService {


    @Override
    public List<GenericGroupByIdResponseEntry> query(ElasticSearchAggregationRequest elasticSearchRequest, String type, String... indices) {
        List<GenericGroupByIdResponseEntry> result = new ArrayList<>();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);

            if (elasticSearchRequest.getFilter() != null) {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), esConfig.qqlParserContext(type).getCtx())).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            List<AbstractAggregationBuilder> aggregationBuilderList = buildAggregations(elasticSearchRequest, mappingIndex);

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);

            log.info("Firing query : {} " + searchRequestBuilder);
            SearchResponse response = null;
            try {
                Instant startESTime = Instant.now();
                long esProcessingStartTime = System.nanoTime();
                response = searchRequestBuilder.execute().get();
                long esProcessingTime = System.nanoTime() - esProcessingStartTime;
                monitoringConfig.getTrafficTableApiEsTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
                Instant finishESTime = Instant.now();
                long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                log.info("ES query for traffic table aggregations took: " + timeElapsed + " ms.");
                log.debug("ES query returned response : {}", response);
                result = this.readAggregationResult(elasticSearchRequest, response);
            } catch (Exception e) {
                throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }
            return result;

        } catch (ITAMElasticSearchException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            StringBuilder errorMessageBldr = new StringBuilder(e.getMessage());
            Throwable cause = e.getCause();

            while (cause != null) {
                errorMessageBldr.append(" ");
                errorMessageBldr.append(cause.getMessage());
                cause = cause.getCause();
            }
            throw new ITAMElasticSearchException("ElasticSearch Query execution failed due to:" + errorMessageBldr.toString(), e);
        }

    }

    @Override
    public List<AbstractAggregationBuilder> buildAggregations(ElasticSearchAggregationRequest elasticSearchRequest, IndexSearchKey indexName) {
        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);
        TermsAggregationBuilder termsAggregationBuilder = null;
        StringBuilder scriptBuilder = new StringBuilder();
        if (elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {
            log.info("Building aggregations for : [{}]", elasticSearchRequest.getGroupByList());
            int groupByListCount = elasticSearchRequest.getGroupByList().size();
            int currentCount = 0;
            for (String groupByFieldStr : elasticSearchRequest.getGroupByList()) {
                try {
                    String groupByFeildToken = groupByFieldStr;
                    Field groupByField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByFieldStr);
                    String groupByFieldType = groupByField.type();
                    if (ElasticConstants.TEXT_STR.equalsIgnoreCase(groupByFieldType)) {
                        //Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(groupByField.fullName() + ".keyword");
                        Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByField.fullName() + ".keyword");
                        if (currGroupByTokenKeywordField != null) {
                            if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                                groupByFeildToken = groupByFeildToken + ".keyword";
                            }
                        }
                    }
                    currentCount++;
                    scriptBuilder.append("doc['").append(groupByFeildToken).append("'].value");
                    if (currentCount < groupByListCount)
                        scriptBuilder.append(" + '#' + ");
                } catch (Exception e) {
                    throw new ITAMElasticSearchException("Exception while building aggregation request for multi field aggregations", e);
                }
            }
        }
        termsAggregationBuilder = getMultiFieldTermsAggregationBuilder(ElasticConstants.MULTIFIELD_TERMS_AGGREGATION_NAME, scriptBuilder.toString());
        // TODO : Note this will aggregate only over these many docs. How about docs are more in number for some asset?
        termsAggregationBuilder.size(esConfig.getGroupByListPageTermsMaxSize());
        if (elasticSearchRequest.getGroupByQueryList() != null && elasticSearchRequest.getGroupByQueryList().size() > 0) {
            for (GroupByQuery groupByQuery : elasticSearchRequest.getGroupByQueryList()) {
                for (GroupByQuery.GroupByField groupByField : groupByQuery.getGroupByFields()) {
                    SumAggregationBuilder sumAggregationBuilder = null;
                    switch (groupByField.getGroupOperation()) {
                        case SUM:
                            //sumAggregationBuilder = AggregationBuilders.sum(groupByQuery.getGroupByField()).field(groupByQuery.getGroupByField());
                            // sumAggregationBuilder = AggregationBuilders.sum(groupByQuery.getGroupByFields().get(0).getFieldName()).field(groupByQuery.getGroupByFields().get(0).getFieldName());
                            sumAggregationBuilder = AggregationBuilders.sum(groupByField.getFieldName()).field(groupByField.getFieldName());

                            break;
                        //Note: as of now only added support of SUM agg, can add as needed
                        default:
                            throw new ITAMElasticSearchException("Operation not yet supported." + groupByQuery.getGroupByFields().get(0).getGroupOperation());
                    }
                    termsAggregationBuilder.subAggregation(sumAggregationBuilder);
                }

            }
            aggregationBuilderList.add(termsAggregationBuilder);
        }
        return aggregationBuilderList;
    }

    @Override
    public List<GenericGroupByIdResponseEntry> readAggregationResult(ElasticSearchAggregationRequest elasticSearchRequest, SearchResponse response) {
        Map<String, Aggregation> aggregationMap = null;
        List<GenericGroupByIdResponseEntry> responseEntries = new ArrayList<>();
        if (response.getHits() != null && response.getHits().getTotalHits() != 0) {
            aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                log.info("ES query returned successfully. Reading aggregation results.");
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);

                Terms filterAgg = (Terms) aggregation;

                List<String> termsFields = elasticSearchRequest.getGroupByList();
                // Get the buckets
                List<? extends Terms.Bucket> buckets = filterAgg.getBuckets();
                if (CollectionUtils.isEmpty(buckets)) {
                    return responseEntries;
                }
                for (Terms.Bucket bucket : buckets) {
                    GenericGroupByIdResponseEntry outerEntry = new GenericGroupByIdResponseEntry();
                    String concatenatedKey = bucket.getKeyAsString();
                    String[] splitKeys = parseConcatenatedMultiFieldKey(concatenatedKey);
                    int splitKeysCount = splitKeys.length;
                    LinkedHashMap<String, String> fieldMap = new LinkedHashMap<>();
                    for (int i = 0; i < termsFields.size(); i++) {
                        String value = (i >= splitKeysCount) || splitKeys[i].equals("null") ? "" : splitKeys[i];
                        fieldMap.put(termsFields.get(i), value);
                    }
                    Long total = 0L;
                    for (GroupByQuery groupByQuery : elasticSearchRequest.getGroupByQueryList()) {
                        for (int i = 0; i < groupByQuery.getGroupByFields().size(); i++) {
                            switch (groupByQuery.getGroupByFields().get(i).getGroupOperation()) {
                                case SUM:
                                    Sum first = (Sum) bucket.getAggregations().get(groupByQuery.getGroupByFields().get(i).getFieldName());
                                    fieldMap.put(getAggregationBucketFieldName(elasticSearchRequest.getCustomAggregationBucketMapping(),
                                            groupByQuery.getGroupByFields().get(i).getFieldName()), "" + Double.valueOf(first.getValue()).longValue());
                                    total = total + Double.valueOf(first.getValue()).longValue();//TODO : Remove this, start using totalBytes instead
                                    break;
                                //Note: as of now only added support of SUM agg, can add as needed
                                default:
                                    throw new ITAMElasticSearchException("Operation not yet supported." + groupByQuery.getGroupByFields().get(i).getGroupOperation());
                            }
                        }
                    }
                    fieldMap.put("total", "" + Long.valueOf(total));
                    if (elasticSearchRequest.getCustomAggregationBucket() != null && elasticSearchRequest.getCustomAggregationBucket().size() > 0) {
                        fieldMap.putAll(elasticSearchRequest.getCustomAggregationBucket());
                    }
                    outerEntry.setFields(fieldMap);
                    responseEntries.add(outerEntry);
                }
            }
        }
        return responseEntries;
    }

    private String[] parseConcatenatedMultiFieldKey(String concatenatedKey) {
        if (!StringUtils.isEmpty(concatenatedKey)) {
            String[] keys = concatenatedKey.split("#");
            return keys;
        }
        return null;
    }

    private String getAggregationBucketFieldName(Map<String, String> customAggregationBucketMapping, String originalName) {
        if (customAggregationBucketMapping != null && customAggregationBucketMapping.size() > 0) {
            if (customAggregationBucketMapping.get(originalName) != null) {
                originalName = customAggregationBucketMapping.get(originalName);
            }
        }
        return originalName;
    }
}
