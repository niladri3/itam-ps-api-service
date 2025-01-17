package com.qualys.itam.psapi.elasticsearch.service;

import com.qualys.elasticsearch.ParsedQuery;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.schema.Field;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.constants.ElasticConstants;
import com.qualys.itam.psapi.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.TrafficSearchResponse;
import com.qualys.itam.psapi.util.Constants;
import com.qualys.itam.psapi.util.ElasticUtils;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.AbstractAggregationBuilder;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.metrics.max.Max;
import org.elasticsearch.search.aggregations.metrics.max.MaxAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.sum.Sum;
import org.elasticsearch.search.aggregations.metrics.sum.SumAggregationBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ElasticSearchService extends AbstractElasticService {


    @Autowired
    private ElasticUtils elasticUtils;

    @Value("${elasticsearch.traffic.static.index.name:itam-traffic-static-idx}")
    private String esTrafficIndexName;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    /**
     * Pagination search. This method is used when complete document source is required.
     *
     * @param request Filter, Sort, PageNumber and PageSize information
     * @param type    Index Type
     * @param indices Index names
     * @return ElasticResult count and elastic documents
     * @throws ITAMElasticSearchException
     */
    public ElasticResult paginationSearch(ElasticPaginationRequest request, String type, String schemaIndex, String[] sourceFields, QueryBuilder customNamedQueryBuilders,
                                          String... indices) throws ITAMElasticSearchException {
        try {
            //return paginationSearch(request.getFilter(), request.getPageNumber(), request.getPageSize(), request.getSortParam(), type, indices);
            return executeSearchRequest(request.getFilter(), request.getPageNumber(), request.getPageSize(), -1, request.getSortParam(), type, schemaIndex, sourceFields,
                    customNamedQueryBuilders, indices);
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }


    /**
     * Pagination search
     *
     * @param filterQuery Document filter
     * @param pageNumber  Page Number
     * @param pageSize    Page Size
     * @param sortParam   Sort parameter
     * @param type        Index Type
     * @param indices     List of indexes to be scanned
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    private ElasticResult executeSearchRequest(String filterQuery, int pageNumber, int pageSize, long keepAlive, String sortParam, String type, String schemaIndex, String[] sourceFields,
                                               QueryBuilder customNamedQueryBuilders, String... indices) throws ITAMElasticSearchException {

        log.debug("Preparing SearchRequestBuilder for indices : [{}]", indices);
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                setIndicesOptions(IndicesOptions.fromOptions
                        (true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);//TODO: Why esConfig.getEsTrafficType() is used instead type, which is being passed

        if (((filterQuery == null || filterQuery.isEmpty()) && (customNamedQueryBuilders == null))) {
            log.debug("No filter provided. Building 'match_all' query.");
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {
            // Using Aggregation
            List<QueryBuilder> builders = null;
            try {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                if (!StringUtils.isEmpty(filterQuery))
                    builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, esConfig.qqlParserContext(type).getCtx())).factory().call();

                BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();

                if (customNamedQueryBuilders != null) {//wrap qql builder with custom named query builder
                    boolQueryBuilder.should(customNamedQueryBuilders);
                    if (builders != null) {
                        builders.forEach(boolQueryBuilder::should);
                        boolQueryBuilder.minimumShouldMatch(2).boost(1).adjustPureNegative(true);
                    } else {
                        boolQueryBuilder.minimumShouldMatch(1).boost(1).adjustPureNegative(true);
                    }
                    searchRequestBuilder.setQuery(boolQueryBuilder);
                } else {
                    if (builders != null)
                        builders.forEach(searchRequestBuilder::setQuery);
                }
            } catch (Exception e) {
                throw new ITAMElasticSearchException("Invalid filter:" + e.getMessage(), e);
            }
        }


        if (keepAlive > -1) {
            // TODO Need to make this as configurable
            searchRequestBuilder.setScroll(new Scroll(TimeValue.timeValueSeconds(keepAlive > 0 ? keepAlive : 6000)));
        } else {
            searchRequestBuilder.setFrom(pageNumber * pageSize);
        }

        if (pageSize > 0) {
            searchRequestBuilder.setSize(pageSize);
        }


        if (sortParam != null) {
            LinkedHashMap<String, String> sortParamMap = elasticUtils.convertMultiJsonToMap(sortParam);
            log.debug("sort parameter map : {}", sortParamMap);
            Iterator<String> iterator = sortParamMap.keySet().iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                if (ElasticConstants.ASC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.ASC);
                else if (ElasticConstants.DESC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.DESC);
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
            }
        }
        if (!ArrayUtils.isEmpty(sourceFields)) {
            searchRequestBuilder.setFetchSource(sourceFields, null);
        }
        log.info("Firing query : " + searchRequestBuilder);
        SearchResponse searchResponse;
        try {
            Instant startESTime = Instant.now();
            long esProcessingStartTime = System.nanoTime();
            searchResponse = searchRequestBuilder.execute().actionGet();
            long esProcessingTime = System.nanoTime() - esProcessingStartTime;
            monitoringConfig.getTrafficVolumeApiTagEsTimer().record("trafficVolumeApi", esProcessingTime);
            Instant finishESTime = Instant.now();
            long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
            log.info("ES paginationSearch took: " + timeElapsed + "ms.");
            log.debug("ES query returned response : {}", searchResponse); // TODO : check readable?
        } catch (Exception e) {
            log.error("Es execution failed in method executeSearchRequest for query : [{}], Error Message: [{}] and exception :  ", searchRequestBuilder, e.getMessage(), e);
            monitoringConfig.getEsExceptionTagCounter().increment("trafficVolumeApi");
            throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
        }

        TrafficSearchResponse elasticResult = new TrafficSearchResponse();
        elasticResult.setSearchHits(searchResponse.getHits());
        SearchHits searchHits = searchResponse.getHits();
        if (searchHits != null) {
            log.info("ES query returned successfully.");
            elasticResult.setScrollId(searchResponse.getScrollId());

            long totalCount = searchHits.getTotalHits();
            elasticResult.setTotalCount(totalCount);

            log.info("Total hits count : [{}]", totalCount);
            SearchHit[] searchHitArray = searchHits.getHits();
            if (searchHitArray != null) {
                LinkedList<Map<String, Object>> dataList = new LinkedList<>();
                for (SearchHit searchHit : searchHitArray) {
                    Map<String, Object> sourceMap = searchHit.getSourceAsMap();
                    sourceMap.put(ElasticConstants.ID, searchHit.getId());
                    dataList.add(sourceMap);
                }
                elasticResult.setData(dataList);
            } else {
                elasticResult.setData(new LinkedList<>());
            }
        }

        log.debug("Returning ElasticResult : {}", elasticResult);
        return elasticResult;
    }

    public ElasticResult countQueryForDiffAggTypes(ElasticSearchRequest elasticSearchRequest, String type, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);
            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            if (elasticSearchRequest.getFilter() != null) {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), esConfig.qqlParserContext(type).getCtx())).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (elasticSearchRequest.getGroupByQueryList() != null && elasticSearchRequest.getGroupByQueryList().size() > 0) {

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareDiffAggTypes(elasticSearchRequest.getGroupByQueryList()
                        , mappingIndex);

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);
                searchRequestBuilder.setSize(0);

                log.info("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    Instant startESTime = Instant.now();
                    long esProcessingStartTime = System.nanoTime();
                    response = searchRequestBuilder.execute().actionGet();
                    long esProcessingTime = System.nanoTime() - esProcessingStartTime;
                    monitoringConfig.getTotalTrafficApiTagEsTimer().record(String.valueOf(elasticSearchRequest.getGroupByList()), esProcessingTime);
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQueryForDiffAggTypes took: " + timeElapsed + " ms.");
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    log.error("Es execution failed in method countQueryForDiffAggTypes for query : [{}], Error Message: [{}] and exception : ", searchRequestBuilder, e.getMessage(), e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
                if (response.getHits().getTotalHits() != 0) {
                    aggregationMap = response.getAggregations().getAsMap();
                }
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);
                    if (aggregation instanceof Sum) {
                        Sum sum = (Sum) aggregation;

                        elasticResult.getGenericCount().put(sum.getName(), sum.getValue());
                    } else if (aggregation instanceof Max) {
                        Max max = (Max) aggregation;

                        elasticResult.getGenericCount().put(max.getName(), max.getValueAsString());
                    }


                }
            } else {
                try {
                    Instant startESTime = Instant.now();
                    SearchResponse response = searchRequestBuilder.execute().actionGet();
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQueryForDiffAggTypes query took: " + timeElapsed + "ms.");
                    // TODO : if(elasticSearchRequest.isNestedTotalCount())
                    elasticResult.getCount().put(Constants.COUNT, response.getHits().getTotalHits());
                    // Set total count
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                } catch (Exception e) {
                    log.error("Es execution failed in method countQueryForDiffAggTypes in elase part for query : [{}], Error Message: [{}] and exception is  ", searchRequestBuilder, e.getMessage(), e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
            }
        } catch (ITAMElasticSearchException e) {
            throw e;
        } catch (Exception e) {
            StringBuilder errorMessageBldr = new StringBuilder(e.getMessage());
            Throwable cause = e.getCause();

            while (cause != null) {
                errorMessageBldr.append(" ");
                errorMessageBldr.append(cause.getMessage());
                cause = cause.getCause();
            }

            throw new ITAMElasticSearchException("ElasticSearch Query execution failed due to:" + errorMessageBldr.toString(), e);
        }

        return elasticResult;
    }


    private List<AbstractAggregationBuilder> prepareDiffAggTypes(List<GroupByQuery> groupByList, IndexSearchKey indexName) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        for (GroupByQuery groupByQuery : groupByList) {

            List<GroupByQuery.GroupByField> groupBy = groupByQuery.getGroupByFields();
            List<String> groupByFieldList = new ArrayList<>();
            String groupByField = groupBy.get(0).getFieldName();

            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByField);
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]", indexName, groupByField, currGroupByTokenField);
            String currGroupByTokenFieldType = currGroupByTokenField.type();


            //Determine if the current group by token has a keyword sub field
            if (ElasticConstants.TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
                // Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, currGroupByTokenField.fullName() + ".keyword");
                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        //groupBy = groupBy + ".keyword";
                        groupByField = groupBy.get(0).getFieldName() + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByField);
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]", indexName, groupByField, currGroupByTokenField);
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByQuery);


            switch (groupByQuery.getGroupByFields().get(0).getGroupOperation()) {
                case SUM:
                    SumAggregationBuilder sumAggregationBuilder = AggregationBuilders.sum(groupByField).field(groupByField);
                    aggregationBuilderList.add(sumAggregationBuilder);
                    break;
                case MAX:
                    MaxAggregationBuilder maxAggregationBuilder = AggregationBuilders.max(groupByField)
                            .format("epoch_millis")
                            .field(groupByField);
                    aggregationBuilderList.add(maxAggregationBuilder);
                    break;
                default:
                    throw new ITAMElasticSearchException("Operation not supported." + groupByQuery.getGroupByFields().get(0).getGroupOperation());
            }

        }
        return aggregationBuilderList;
    }

    /**
     * Given a an attribute, appends .keyword if required.
     * TODO : Reuse for group by.
     *
     * @param sortField
     * @return
     */
    private String prePareSortField(String sortField, IndexSearchKey indexName) {
        Field esSortField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, sortField);
        String esSortFieldType = esSortField.type();

        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(esSortFieldType)) {
            Field esSortFieldKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, esSortField.fullName() + ".keyword");
            if (esSortFieldKeywordField != null) {
                String keywordFieldType = esSortFieldKeywordField.type();
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(esSortFieldKeywordField.type())) {
                    return sortField + ".keyword";
                }
            }

        }

        return sortField;
    }
}
