package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.ParsedQuery;
import com.qualys.elasticsearch.schema.Field;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.code.ElasticSearchErrorCode;
import com.qualys.itam.psapi.elasticsearch.code.QQLValidationError;
import com.qualys.itam.psapi.elasticsearch.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.request.DateHistogramESRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticScrollRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ESAssetIdsSearchResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.elasticsearch.util.ElasticSearchUtil;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.service.GroupBYOperation;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.common.Strings;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.AbstractAggregationBuilder;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.InternalAggregations;
import org.elasticsearch.search.aggregations.bucket.MultiBucketsAggregation;
import org.elasticsearch.search.aggregations.bucket.filter.Filter;
import org.elasticsearch.search.aggregations.bucket.filter.InternalFilter;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramInterval;
import org.elasticsearch.search.aggregations.bucket.histogram.Histogram;
import org.elasticsearch.search.aggregations.bucket.nested.InternalNested;
import org.elasticsearch.search.aggregations.bucket.nested.Nested;
import org.elasticsearch.search.aggregations.bucket.nested.NestedAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.cardinality.Cardinality;
import org.elasticsearch.search.aggregations.metrics.cardinality.CardinalityAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.sum.InternalSum;
import org.elasticsearch.search.aggregations.metrics.sum.Sum;
import org.elasticsearch.search.aggregations.metrics.sum.SumAggregationBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.joda.time.DateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
public class ElasticSearchService extends AbstractElasticService {

    private static final String type = "type";
    private static final String ASC = "asc";
    private static final String DESC = "desc";
    private static final String COUNT_ASC = "count_asc";
    private static final String COUNT_DESC = "count_desc";
    private static final String PROPERTIES = "properties";
    private static final String DATE_STR = "date";
    private static final String ID = "id";
    private static final String NESTED_STR = "nested";
    private static final String TEXT_STR = "text";
    private static final String KEYWORD_STRING = "keyword";
    private static final String ES_CUSTOMERID_PROPERTY_NAME = "customerId";
    private static final String ES_LEASSETID_PROPERTY_NAME = "leAssetId";
    private static final String ES_ASSETUUID_PROPERTY_NAME = "assetUUID";

    private static final String ITAM_FILTERED_AGGREGATION_NAME = "filtered";
    private static final String TOTAL_COUNT_AGGREGATION_SUFFIX = ".terms";
    private static final String MULTIFIELD_TERMS_AGGREGATION_NAME = "multifield.terms";

    private static final long CARDINALITY_PRECISION_THRESHOLD = 40000;
    private static final int TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE = 100000;

    @Autowired
    private ElasticSearchUtil elasticSearchUtil;

    @Value("${elasticsearch.traffic.static.index.name:itam-traffic-idx1-v1}")
    private String esTrafficIndexName;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    /**
     * Get documents after applying filter.
     *
     * @param elasticSearchRequest Search request
     * @param type                 Index type
     * @param schemaIndex          Index name to read schema (mapping) from
     * @param indexName            Index name
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    public ElasticResult search(ElasticSearchRequest elasticSearchRequest, String type, String schemaIndex, String... indexName) throws ITAMElasticSearchException {

        try {
            //return paginationSearch(elasticSearchRequest.getFilter(), 0, 10, null, type, indexName);
            return executeSearchRequest(elasticSearchRequest.getFilter(), 0, 10, -1, null, type, schemaIndex, indexName);
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }


    /**
     * Pagination search
     *
     * @param request Filter, Sort, PageNumber and PageSize information
     * @param type    Index Type
     * @param indices Index names
     * @return ElasticResult count and elastic documents
     * @throws ITAMElasticSearchException
     */
    public ElasticResult paginationSearch(ElasticPaginationRequest request, String type, String schemaIndex, String... indices) throws ITAMElasticSearchException {
        try {
            //return paginationSearch(request.getFilter(), request.getPageNumber(), request.getPageSize(), request.getSortParam(), type, indices);
            return executeSearchRequest(request.getFilter(), request.getPageNumber(), request.getPageSize(), -1, request.getSortParam(), type, schemaIndex, indices);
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
    private ElasticResult executeSearchRequest(String filterQuery, int pageNumber, int pageSize, long keepAlive, String sortParam, String type, String schemaIndex, String... indices) throws ITAMElasticSearchException {

        log.debug("Preparing SearchRequestBuilder for indices : [{}]", indices);
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                setIndicesOptions(IndicesOptions.fromOptions
                        (true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        if (filterQuery == null || filterQuery.isEmpty()) {
            log.debug("No filter provided. Building 'match_all' query.");
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {
            // Using Aggregation
            List<QueryBuilder> builders;
            try {

                builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", schemaIndex))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            } catch (Exception e) {
                throw new ITAMElasticSearchException("Invalid filter:" + e.getMessage(), e);
            }
        }


        if (keepAlive > -1) {
            searchRequestBuilder.setScroll(new Scroll(TimeValue.timeValueSeconds(keepAlive > 0 ? keepAlive : 60)));
        } else {
            searchRequestBuilder.setFrom(pageNumber * pageSize);
        }

        if (pageSize > 0) {
            searchRequestBuilder.setSize(pageSize);
        }


        if (sortParam != null) {
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sortParam);
            log.debug("sort parameter map : {}", sortParamMap);
            Iterator<String> iterator = sortParamMap.keySet().iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                if (ASC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, schemaIndex), SortOrder.ASC);
                else if (DESC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, schemaIndex), SortOrder.DESC);
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
            }
        }

        log.info("Firing query : " + searchRequestBuilder);
        SearchResponse searchResponse;
        try {
            Instant startESTime = Instant.now();
            searchResponse = searchRequestBuilder.execute().actionGet();
            Instant finishESTime = Instant.now();
            long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
            log.info("ES paginationSearch took: " + timeElapsed + "ms.");
            log.debug("ES query returned response : {}", searchResponse); // TODO : check readable?
        } catch (Exception e) {
            monitoringConfig.getEsReadExceptionMeter().mark();
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
        }

        ElasticResult elasticResult = new ElasticResult();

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
                    Map<String, Object> sourceMap = searchHit.getSource();
                    sourceMap.put(ID, searchHit.getId());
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


    /**
     * Get document count after applying filter and group by fields.
     *
     * @param elasticSearchRequest Search request
     * @param type                 Index Type
     * @param indices              List of indexes to be scanned
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    public ElasticResult countQuery(ElasticSearchRequest elasticSearchRequest, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }

            if (elasticSearchRequest.getFilter() != null) {

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", staticIndex))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareGroupBy(elasticSearchRequest.getGroupByList(),
                        elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);

                log.info("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    Instant startESTime = Instant.now();
                    response = searchRequestBuilder.execute().actionGet();
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQuery took: " + timeElapsed + " ms.");
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsReadExceptionMeter().mark();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);

                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;
                        if (elasticSearchRequest.isNeedNestedTotalCount()) {
                            // Set total count
                            elasticResult.setTotalCount(nestedAggr.getDocCount());
                        }
                        // Get the subaggregations
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();

                        // For each subaggregation
                        //nestedAggr.getAggregations().getAsMap().keySet().iterator().next().toString();

                        Map<String, Aggregation> nestedAggrMap = internalAggregations.getAsMap();
                        Iterator<String> nestedSubAggrIterator = nestedAggrMap.keySet().iterator();
                        while (nestedSubAggrIterator.hasNext()) {
                            String nestedSubAggrKey = nestedSubAggrIterator.next();
                            if (internalAggregations.get(nestedSubAggrKey) instanceof Terms) {
                                Terms termsBucket = internalAggregations.get(nestedSubAggrKey);
                                for (Terms.Bucket bucket : termsBucket.getBuckets()) {
                                    elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                                }
                            } else {
                                if (internalAggregations.get(nestedSubAggrKey) instanceof Cardinality) {
                                    Cardinality cardinality = internalAggregations.get(nestedSubAggrKey);
                                    // Set bucket count
                                    elasticResult.setBucketCount(cardinality.getValue());
                                }
                            }
                        }
                    } else {
                        if (aggregation instanceof MultiBucketsAggregation) {
                            MultiBucketsAggregation multiBucketsAggregation = (MultiBucketsAggregation) aggregation;

                            for (MultiBucketsAggregation.Bucket bucket : multiBucketsAggregation.getBuckets())
                                elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                        } else {
                            if (aggregation instanceof Cardinality) {
                                Cardinality cardinality = (Cardinality) aggregation;
                                // Set bucket count
                                elasticResult.setBucketCount(cardinality.getValue());
                            }
                        }
                    }

                }
            } else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                // Set total count
                elasticResult.setTotalCount(response.getHits().getTotalHits());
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
            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            if (elasticSearchRequest.getFilter() != null) {

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", esTrafficIndexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (elasticSearchRequest.getGroupByQueryList() != null && elasticSearchRequest.getGroupByQueryList().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareDiffAggTypes(elasticSearchRequest.getGroupByQueryList()
                , esTrafficIndexName);

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);

                log.info("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    Instant startESTime = Instant.now();
                    response = searchRequestBuilder.execute().actionGet();
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQueryForDiffAggTypes took: " + timeElapsed + " ms.");
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsReadExceptionMeter().mark();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);
                    if (aggregation instanceof Sum) {
                        Sum sum = (Sum) aggregation;

                        elasticResult.getGenericCount().put(sum.getName(), sum.getValue());
                    }


                }
            } else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                // Set total count
                elasticResult.setTotalCount(response.getHits().getTotalHits());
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

    public ElasticResult countQueryDateHistogram(DateHistogramESRequest dateHistogramESRequest, String type, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            if (dateHistogramESRequest.getFilter() != null) {

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(dateHistogramESRequest.getFilter(), ImmutableMap.of("platform.entityClass", esTrafficIndexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (dateHistogramESRequest.getAggFields() != null && dateHistogramESRequest.getAggFields().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareDateHistogramGroupBy(dateHistogramESRequest.getDateField(), dateHistogramESRequest.getAggFields(),
                        dateHistogramESRequest.isNeedNestedTotalCount(), dateHistogramESRequest.getLimit(), dateHistogramESRequest.getSort(), dateHistogramESRequest.getInterval(), esTrafficIndexName);

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);

                log.debug("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    response = searchRequestBuilder.execute().actionGet();
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsReadExceptionMeter().mark();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!dateHistogramESRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);
                    if (aggregation instanceof MultiBucketsAggregation) {
                        MultiBucketsAggregation multiBucketsAggregation = (MultiBucketsAggregation) aggregation;

                        Map<String, List<List>> histogramESResults = elasticResult.getHistogramESResults();
                        for (Map.Entry<String, GroupBYOperation> groupByEntry : dateHistogramESRequest.getAggFields().entrySet()) {
                            histogramESResults.put(groupByEntry.getKey(), new ArrayList<>());
                        }
                        for (MultiBucketsAggregation.Bucket bucket : multiBucketsAggregation.getBuckets()) {
                            DateTime bucketKey = (DateTime) bucket.getKey();
                            for (Map.Entry<String, GroupBYOperation> groupByEntry : dateHistogramESRequest.getAggFields().entrySet()) {
                                switch (groupByEntry.getValue()) {
                                    // NOTE : Only sum supported.
                                    case SUM: InternalSum sum = bucket.getAggregations().get(groupByEntry.getKey());
                                                histogramESResults.get(groupByEntry.getKey()).add(new ArrayList(){{ add(((DateTime) bucket.getKey()).getMillis());
                                                add(sum.getValue());}});
                                                break;
                                    default: continue; // TODO : Revisit
                                }


                            }
                        }
                    }
                }
            } else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                // Set total count
                elasticResult.setTotalCount(response.getHits().getTotalHits());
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
    /**
     * Get document count after applying filter and group by fields.
     *
     * @param elasticSearchRequest Search request
     * @param type                 Index Type
     * @param indices              List of indexes to be scanned
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    public ElasticResult countQueryOld(ElasticSearchRequest elasticSearchRequest, String type, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.info("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            if (elasticSearchRequest.getFilter() != null) {

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", indexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareGroupBy(elasticSearchRequest.getGroupByList(),
                        elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                log.debug("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    response = searchRequestBuilder.execute().actionGet();
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsReadExceptionMeter().mark();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().totalHits());
                }

                Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);

                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;
                        if (elasticSearchRequest.isNeedNestedTotalCount()) {
                            elasticResult.setTotalCount(nestedAggr.getDocCount());
                        }
                        // Get the subaggregations
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();

                        // For each subaggregation
                        //nestedAggr.getAggregations().getAsMap().keySet().iterator().next().toString();

                        Map<String, Aggregation> nestedAggrMap = internalAggregations.getAsMap();
                        Iterator<String> nestedSubAggrIterator = nestedAggrMap.keySet().iterator();
                        while (nestedSubAggrIterator.hasNext()) {
                            String nestedSubAggrKey = nestedSubAggrIterator.next();
                            Terms termsBucket = internalAggregations.get(nestedSubAggrKey);
                            for (Terms.Bucket bucket : termsBucket.getBuckets()) {
                                elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                            }
                        }
                    } else {
                        MultiBucketsAggregation multiBucketsAggregation = (MultiBucketsAggregation) aggregation;

                        for (MultiBucketsAggregation.Bucket bucket : multiBucketsAggregation.getBuckets())
                            elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                    }

                }
            } else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                elasticResult.setTotalCount(response.getHits().getTotalHits());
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


    /**
     * Software - Get document count after applying filter and group by fields.
     *
     * @param elasticSearchRequest Search request
     * @param type                 Index Type
     * @param indices              List of indexes to be scanned
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    public ElasticResult countQuerySoftware(ElasticSearchRequest elasticSearchRequest, String type, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.info("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            List<QueryBuilder> filterQueriesForGroupBy = new ArrayList<QueryBuilder>();

            if (elasticSearchRequest.getFilter() != null) {

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", indexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);

                //Parse the QueryBuilder object
                // Below is only for Software

                if (builders != null) {
                    QueryBuilder qb = builders.get(0);
                    if (qb instanceof BoolQueryBuilder) {
                        List<QueryBuilder> boolQBList = ((BoolQueryBuilder) qb).should();
                        // Iterate through boolQBList
                        for (QueryBuilder bqb : boolQBList) {
                            if (bqb instanceof NestedQueryBuilder) {
                                NestedQueryBuilder nqb = (NestedQueryBuilder) bqb;
                                if (nqb.query().toString().contains("software.")) {
                                    filterQueriesForGroupBy.add(nqb.query());
                                }
                            } else if (bqb instanceof BoolQueryBuilder) {
                                List<NestedQueryBuilder> resNQBList = new ArrayList<NestedQueryBuilder>();
                                List<NestedQueryBuilder> nqbFromBoolList = parseBoolQBForSoftwareNestedQB(bqb, resNQBList);
                                for (NestedQueryBuilder currNqb : nqbFromBoolList) {
                                    filterQueriesForGroupBy.add(currNqb.query());
                                }
                            }
                        }

                    }
                }
            }

            if (elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {

                //String newFilterQuery = "software.category2: `Reporting` AND software.update: `RTM`"; // Works
                // String newFilterQuery = "operatingSystem.publisher: `Microsoft` and software: (category2: `Reporting` AND update: `RTM`)"; // Does not work
                // parse the software portion from the filter query and populate into software filter query

                //String newFilterQuery = "software: (category2: `Reporting` AND update: `RTM`)"; // Does not work
                // Manually parse the query filter to extract out only those relevant to software to pass as filter to aggregation for software search tab

                QueryBuilder filterQb = null;
                if (!filterQueriesForGroupBy.isEmpty()) {
                    int filterQueriesForGroupBySize = filterQueriesForGroupBy.size();
                    if ( filterQueriesForGroupBySize == 1) {
                        filterQb = filterQueriesForGroupBy.get(0);
                    } else {
                        BoolQueryBuilder boolFilterQB = new BoolQueryBuilder();
                        for (QueryBuilder currFilterQB : filterQueriesForGroupBy) {
                            boolFilterQB.should(currFilterQB);
                        }
                        int minShouldMatches;
                        if (filterQueriesForGroupBySize == 2) {
                            minShouldMatches = 1;
                        } else {
                            minShouldMatches = (filterQueriesForGroupBySize % 2 == 0) ? (filterQueriesForGroupBySize/2) + 1 : (filterQueriesForGroupBySize + 1)/2;
                        }
                        boolFilterQB.minimumShouldMatch(minShouldMatches);
                        filterQb = boolFilterQB;
                    }

                }

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareGroupBySoftware(filterQb, elasticSearchRequest.getGroupByList(),
                        elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
                searchRequestBuilder.setFetchSource(false);

                log.info("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    Instant startESTime = Instant.now();
                    response = searchRequestBuilder.execute().get();
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQuerySoftware took: " + timeElapsed + " ms.");
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsReadExceptionMeter().mark();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().totalHits());
                }

                Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
                Iterator<String> keyIterator = aggregationMap.keySet().iterator();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    Aggregation aggregation = aggregationMap.get(key);

                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;
                        if (elasticSearchRequest.isNeedNestedTotalCount()) {
                            elasticResult.setTotalCount(nestedAggr.getDocCount());
                        }
                        // Get the subaggregations
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();

                        // For each subaggregation
                        //nestedAggr.getAggregations().getAsMap().keySet().iterator().next().toString();

                        /*

                        Map<String, Aggregation> nestedAggrMap = internalAggregations.getAsMap();
                        Iterator<String> nestedSubAggrIterator = nestedAggrMap.keySet().iterator();
                        while (nestedSubAggrIterator.hasNext()) {
                            String nestedSubAggrKey = nestedSubAggrIterator.next();
                            Terms termsBucket = internalAggregations.get(nestedSubAggrKey);
                            for (Terms.Bucket bucket : termsBucket.getBuckets()) {
                                elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                            }
                        }
                        */

                        //Sowmya
                        InternalFilter filterAgg = (InternalFilter) internalAggregations.get("filtered");
                        if (filterAgg != null) {
                            Map<String, Aggregation> filteredAggregationMap = filterAgg.getAggregations().getAsMap();
                            Iterator<String> filterAggMapIterator = filteredAggregationMap.keySet().iterator();
                            while (filterAggMapIterator.hasNext()) {
                                String filterAggkey = filterAggMapIterator.next();
                                Terms termsBucket = (Terms) filteredAggregationMap.get(filterAggkey);
                                for (Terms.Bucket bucket : termsBucket.getBuckets()) {
                                    elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                                }
                            }
                        } else {
                            Map<String, Aggregation> nestedAggrMap = internalAggregations.getAsMap();
                            Iterator<String> nestedSubAggrIterator = nestedAggrMap.keySet().iterator();
                            while (nestedSubAggrIterator.hasNext()) {
                                String nestedSubAggrKey = nestedSubAggrIterator.next();
                                Terms termsBucket = internalAggregations.get(nestedSubAggrKey);
                                for (Terms.Bucket bucket : termsBucket.getBuckets()) {
                                    elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                                }
                            }
                        }


                        // End

                    } else {
                        MultiBucketsAggregation multiBucketsAggregation = (MultiBucketsAggregation) aggregation;

                        for (MultiBucketsAggregation.Bucket bucket : multiBucketsAggregation.getBuckets())
                            elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                    }

                }
            } else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                elasticResult.setTotalCount(response.getHits().getTotalHits());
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


    public List<NestedQueryBuilder> parseBoolQBForSoftwareNestedQB(QueryBuilder bqb, List<NestedQueryBuilder> resNQBList) {
        List<QueryBuilder> boolQBList = ((BoolQueryBuilder) bqb).should();
        for (QueryBuilder currBqb : boolQBList) {
            if (currBqb instanceof NestedQueryBuilder) {
                NestedQueryBuilder currNqb = (NestedQueryBuilder) currBqb;
                if (currNqb.query().toString().contains("software.")) {
                    resNQBList.add(currNqb);
                }
            }
            else if (currBqb instanceof BoolQueryBuilder) {
                parseBoolQBForSoftwareNestedQB(currBqb, resNQBList);
            }
        }
        return resNQBList;
    }


    public List<SubGroupByResponseEntry> countQueryWithBiFieldSubAggs(ElasticSearchRequest elasticSearchRequest, String filter, String type, String... indices) throws ITAMElasticSearchException {
        List<SubGroupByResponseEntry> result = new ArrayList<>();
        try {
            log.info("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = esConfig.getEsPSAssetStaticIndexName();
            if (elasticSearchRequest.getFilter() != null) {
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", indexName))).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            String filterQuery = filter;
            String[] filterArray = null;
            if (!StringUtils.isEmpty(filterArray)) {
                filterArray = filter.split(":");
            }
            /*if(elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {*/
            List<AbstractAggregationBuilder> aggregationBuilderList = prepareBiFieldSubAggregations(elasticSearchRequest.getFilter(), elasticSearchRequest.getGroupByList(),
                    elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);

            log.info("Firing query : {} " + searchRequestBuilder);
            SearchResponse response = null;
            try {
                Instant startESTime = Instant.now();
                response = searchRequestBuilder.execute().get();
                Instant finishESTime = Instant.now();
                long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                log.info("ES countQueryWithBiFieldAggs took: " + timeElapsed + " ms.");
                log.debug("ES query returned response : {}", response); // TODO : check readable?
            } catch (Exception e) {
                monitoringConfig.getEsReadExceptionMeter().mark();
                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }


            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                log.info("ES query returned successfully. Reading aggregation results.");
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);

                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    Terms outerTermsAgg = null;
                        /*if (!StringUtils.isEmpty(filterQuery)) {*/
                    Filter filterAgg = (Filter) aggregation;
                    outerTermsAgg = filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                        /*} else {*/
                    /*if (aggregation instanceof InternalNested) {*/
                            /*outerTermsAgg = (Terms) aggregation;
                        }*/
                    //outerEntry.setCount(nestedAggr.getDocCount());

                    // Get the buckets
                    List<? extends Terms.Bucket> buckets = outerTermsAgg.getBuckets();

                    for (Terms.Bucket bucket : buckets) {
                        SubGroupByResponseEntry outerEntry = new SubGroupByResponseEntry();
                        outerEntry.setFieldName(bucket.getKeyAsString());
                        outerEntry.setCount(bucket.getDocCount());

                        Terms innerTerms = bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(1));

                        List<? extends Terms.Bucket> innerBuckets = innerTerms.getBuckets();

                        List<SubGroupByResponseEntry> innerList = new ArrayList<>();
                        for (Terms.Bucket bucket1 : innerBuckets) {
                            SubGroupByResponseEntry innerEntry = new SubGroupByResponseEntry();
                            innerEntry.setFieldName(bucket1.getKeyAsString());
                            innerEntry.setCount(bucket1.getDocCount());
                            innerList.add(innerEntry);
                        }

                        outerEntry.setSubFields(innerList);
                        result.add(outerEntry);
                    }
                } else {

                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;

                        // Get the subaggregations
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();

                        // For each subaggregation
                        //nestedAggr.getAggregations().getAsMap().keySet().iterator().next().toString();

                        Map<String, Aggregation> outerAggrMap = null;
                        Iterator<Map.Entry<String, Aggregation>> outerAggrIterator = null;
                        Terms outerTermsAgg = null;
                            /*if (!StringUtils.isEmpty(filter)) {*/
                        Filter filterAgg = (Filter) internalAggregations.get("filtered");
                        outerTermsAgg = (Terms) filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                                /*while (filterAggIterator.hasNext()) {
                                    outerAggrMap = filterAggIterator.next().getValue(elasticSearchRequest.getGroupByList().get(0));
                                }*/
                            /*} else {

                                outerAggrMap = internalAggregations.getAsMap();
                                outerAggrIterator = outerAggrMap.entrySet().iterator();
                                if (outerAggrIterator.hasNext()) {
                                    Map.Entry<String, Aggregation> nestedOuterAggrKey = outerAggrIterator.next();
                                    outerTermsAgg = (Terms) nestedOuterAggrKey.getValue(); // cat1
                                }
                            }*/
                        // Get the buckets
                        List<? extends Terms.Bucket> buckets = outerTermsAgg.getBuckets();

                        for (Terms.Bucket bucket : buckets) {
                            SubGroupByResponseEntry outerEntry = new SubGroupByResponseEntry();
                            outerEntry.setFieldName(bucket.getKeyAsString());
                            outerEntry.setCount(bucket.getDocCount());

                            Terms innerTerms = bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(1));

                            List<? extends Terms.Bucket> innerBuckets = innerTerms.getBuckets();

                            List<SubGroupByResponseEntry> innerList = new ArrayList<>();
                            for (Terms.Bucket bucket1 : innerBuckets) {
                                SubGroupByResponseEntry innerEntry = new SubGroupByResponseEntry();
                                innerEntry.setFieldName(bucket1.getKeyAsString());
                                innerEntry.setCount(bucket1.getDocCount());
                                innerList.add(innerEntry);
                            }

                            outerEntry.setSubFields(innerList);
                            result.add(outerEntry);
                        }

                    }
                }
            }


                    /* else {
                        MultiBucketsAggregation multiBucketsAggregation = (MultiBucketsAggregation) aggregation;

                        for(MultiBucketsAggregation.Bucket bucket : multiBucketsAggregation.getBuckets())
                            elasticResult.getCount().put(bucket.getKeyAsString(), bucket.getDocCount());
                    }*/

                /*}*/
            /*} else {
                SearchResponse response = searchRequestBuilder.execute().actionGet();
                // TODO : if(elasticSearchRequest.isNestedTotalCount())
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                elasticResult.setTotalCount(response.getHits().totalHits());
                System.out.println("else : response.getHits().totalHits() : " + response.getHits().totalHits());
            }*/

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

    public List<GenericGroupByIdResponseEntry> countQueryWithTriFieldSubAggs(ElasticSearchRequest elasticSearchRequest, String type, String... indices) throws ITAMElasticSearchException {
        List<GenericGroupByIdResponseEntry> result = new ArrayList<>();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = indices[0];
            if (elasticSearchRequest.getFilter() != null) {
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", esTrafficIndexName))).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            List<AbstractAggregationBuilder> aggregationBuilderList = prepareTriFieldSubAggregations(elasticSearchRequest.getFilter(), elasticSearchRequest.getGroupByList(),
                    elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval(), esTrafficIndexName);

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);

            log.info("Firing query : {} " + searchRequestBuilder);
            SearchResponse response = null;
            try {
                Instant startESTime = Instant.now();
                response = searchRequestBuilder.execute().get();
                Instant finishESTime = Instant.now();
                long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                log.info("ES countQueryWithTriFieldSubAggs took: " + timeElapsed + " ms.");
                log.debug("ES query returned response : {}", response);
            } catch (Exception e) {

                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }

            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                log.info("ES query returned successfully. Reading aggregation results.");
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);

                Terms filterAgg = (Terms) aggregation;
                /*Terms outerTermsAgg = filterAgg.getAggregations().get(MULTIFIELD_TERMS_AGGREGATION_NAME);*/
                result = readTriFieldAggregations(elasticSearchRequest, filterAgg);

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

    private List<GenericGroupByIdResponseEntry> readTriFieldAggregations(ElasticSearchRequest elasticSearchRequest, Terms outerTermsAgg) {
        List<String> termsFields = elasticSearchRequest.getGroupByList().subList(0, 4);
        List<GenericGroupByIdResponseEntry> responseEntries = new ArrayList<>();
        // Get the buckets
        List<? extends Terms.Bucket> buckets = outerTermsAgg.getBuckets();
        if (CollectionUtils.isEmpty(buckets)) {
            return responseEntries;
        }

        for (Terms.Bucket bucket : buckets) {
            GenericGroupByIdResponseEntry outerEntry = new GenericGroupByIdResponseEntry();
            String concatenatedKey = bucket.getKeyAsString();
            String [] splitKeys = parseConcatenatedMultiFieldKey(concatenatedKey);
            LinkedHashMap<String, String> fieldMap = new LinkedHashMap<>();
            for (int i = 0; i<splitKeys.length; i++) {
                fieldMap.put(termsFields.get(i), splitKeys[i]);
            }
            Sum first = (Sum) bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(4));
            fieldMap.put(elasticSearchRequest.getGroupByList().get(4), "" + first.getValue());
            Sum second = (Sum) bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(5));
            fieldMap.put(elasticSearchRequest.getGroupByList().get(5), "" + second.getValue());
            fieldMap.put("total", "" + (first.getValue() + second.getValue()));
            outerEntry.setFields(fieldMap);
            responseEntries.add(outerEntry);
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

    private List<AbstractAggregationBuilder> prepareGroupBy(List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }

        for (String groupByStr : groupByList) {
            //String type = (String) getGroupByType(groupByStr, fieldTypeMap);

            // TODO : Parameter
            String indexName = esConfig.getEsPSAssetStaticIndexName();
            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            String currGroupByTokenFieldType = currGroupByTokenField.type();


            //Determine if the current group by token has a keyword sub field
            if (TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        groupByStr = groupByStr + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            boolean isNested = currGroupByTokenField.isNested();
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByStr);

            if (DATE_STR.equalsIgnoreCase(type)) {
                DateHistogramAggregationBuilder aggBuilder = AggregationBuilders.dateHistogram(groupByStr).field(groupByStr);

                if (interval != null)
                    aggBuilder.dateHistogramInterval(new DateHistogramInterval(interval));
                else
                    aggBuilder.dateHistogramInterval(DateHistogramInterval.YEAR);

                addTimeSort(sortMap, aggBuilder, groupByStr);

                aggregationBuilderList.add(aggBuilder);
            }
            if (isNested && needNestedAgg) {

                //String nestedPath = getNestingPath(groupByStr, null, fieldTypeMap);
                String nestedPath = currGroupByTokenField.nestPath();

                NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);
                TermsAggregationBuilder termsAggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);

                termsAggBuilder.size(TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);
                nestedAggrBuilder.subAggregation(termsAggBuilder);
                nestedAggrBuilder.subAggregation(getCardinalityAggregationBuilder(groupByStr + TOTAL_COUNT_AGGREGATION_SUFFIX, groupByStr));
                aggregationBuilderList.add(nestedAggrBuilder);
            } else {
                TermsAggregationBuilder aggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                addTermSort(sortMap, aggBuilder, groupByStr);

                aggBuilder.size(TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);

                aggregationBuilderList.add(getCardinalityAggregationBuilder(groupByStr + TOTAL_COUNT_AGGREGATION_SUFFIX, groupByStr));
                aggregationBuilderList.add(aggBuilder);
            }
        }
        return aggregationBuilderList;
    }
    private List<AbstractAggregationBuilder> prepareDiffAggTypes(List<GroupByQuery> groupByList, String indexName) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);



        for (GroupByQuery groupByQuery : groupByList) {
            String groupBy = groupByQuery.getGroupByField();

            // TODO : Parameter
            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupBy);
            String currGroupByTokenFieldType = currGroupByTokenField.type();


            //Determine if the current group by token has a keyword sub field
            if (TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        groupBy = groupBy + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupBy);
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByQuery);

            switch (groupByQuery.getOperation()) {
                case "SUM" : SumAggregationBuilder sumAggregationBuilder = AggregationBuilders.sum(groupBy).field(groupBy);
                    aggregationBuilderList.add(sumAggregationBuilder);
                    break;
                default :  throw new ITAMElasticSearchException("Operation not supported." + groupByQuery.getOperation());
            }



        }
        return aggregationBuilderList;
    }
    private List<AbstractAggregationBuilder> prepareDateHistogramGroupBy(String dateField, Map<String, GroupBYOperation> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval, String indexName) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }


        Field dateGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, dateField);
        String dateGroupByTokenFieldType = dateGroupByTokenField.type();
        boolean isNested = dateGroupByTokenField.isNested();
        String type = dateGroupByTokenFieldType;
        if (type == null /*|| !DATE_STR.equalsIgnoreCase(type)*/) {
            throw new ITAMElasticSearchException("Invalid groupBy field :" + dateField);
        }
        DateHistogramAggregationBuilder parentHistogramAggBuilder = null;
        /*if (DATE_STR.equalsIgnoreCase(type)) {*/
            parentHistogramAggBuilder = AggregationBuilders.dateHistogram(dateField).field(dateField);
            if (interval != null)
                parentHistogramAggBuilder.dateHistogramInterval(new DateHistogramInterval(interval));
            else
                parentHistogramAggBuilder.dateHistogramInterval(DateHistogramInterval.YEAR);
            addTimeSort(sortMap, parentHistogramAggBuilder, dateField);
            aggregationBuilderList.add(parentHistogramAggBuilder);
        /*}*/
        for (Map.Entry<String, GroupBYOperation> groupByEntry : groupByList.entrySet()) {
            switch (groupByEntry.getValue()) {
                case SUM: SumAggregationBuilder sumAggregationBuilder = AggregationBuilders.sum(groupByEntry.getKey()).field(groupByEntry.getKey());
                            parentHistogramAggBuilder.subAggregation(sumAggregationBuilder);
                            break;
                default :  throw new ITAMElasticSearchException("Operation not supported." + groupByEntry.getValue());
            }
        }
        return aggregationBuilderList;
    }

    private CardinalityAggregationBuilder getCardinalityAggregationBuilder(String aggName, String groupByField) {
        CardinalityAggregationBuilder cardinality = AggregationBuilders
                .cardinality(aggName);
        cardinality.field(groupByField);
        cardinality.precisionThreshold(CARDINALITY_PRECISION_THRESHOLD);
        return cardinality;
    }

    private CardinalityAggregationBuilder getMultiFieldCardinalityAggregationBuilder(String aggName, String scriptString) {
        CardinalityAggregationBuilder cardinality = AggregationBuilders
                .cardinality(aggName);
        cardinality.precisionThreshold(CARDINALITY_PRECISION_THRESHOLD);
        Script script = new Script(scriptString);
        cardinality.script(script);
        return cardinality;
    }

    private TermsAggregationBuilder getMultiFieldTermsAggregationBuilder(String aggName, String scriptString) {
        TermsAggregationBuilder terms = AggregationBuilders
                .terms(aggName);
        Script script = new Script(scriptString);
        terms.script(script);
        return terms;
    }

    private List<AbstractAggregationBuilder> prepareGroupByOld(List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }

        for (String groupByStr : groupByList) {
            //String type = (String) getGroupByType(groupByStr, fieldTypeMap);

            // TODO : Parameter
            String indexName = esConfig.getEsPSAssetStaticIndexName();
            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            String currGroupByTokenFieldType = currGroupByTokenField.type();


            //Determine if the current group by token has a keyword sub field
            if (TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        groupByStr = groupByStr + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            boolean isNested = currGroupByTokenField.isNested();
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByStr);

            if (DATE_STR.equalsIgnoreCase(type)) {
                DateHistogramAggregationBuilder aggBuilder = AggregationBuilders.dateHistogram(groupByStr).field(groupByStr);

                if (interval != null)
                    aggBuilder.dateHistogramInterval(new DateHistogramInterval(interval));
                else
                    aggBuilder.dateHistogramInterval(DateHistogramInterval.YEAR);

                addTimeSort(sortMap, aggBuilder, groupByStr);

                aggregationBuilderList.add(aggBuilder);
            }
            if (isNested && needNestedAgg) {

                //String nestedPath = getNestingPath(groupByStr, null, fieldTypeMap);
                String nestedPath = currGroupByTokenField.nestPath();
                //NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested(groupByStr, groupByStr);

                //NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", "software");
                NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);
                TermsAggregationBuilder termsAggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                if (limit != null)
                    termsAggBuilder.size(limit.intValue());
                nestedAggrBuilder.subAggregation(termsAggBuilder);
                aggregationBuilderList.add(nestedAggrBuilder);
            } else {
                TermsAggregationBuilder aggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                addTermSort(sortMap, aggBuilder, groupByStr);

                if (limit != null)
                    aggBuilder.size(limit.intValue());

                aggregationBuilderList.add(aggBuilder);
            }
        }
        return aggregationBuilderList;
    }


    private List<AbstractAggregationBuilder> prepareGroupBySoftware(QueryBuilder filterQb, List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval) throws Exception {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }


        String indexName = esConfig.getEsPSAssetStaticIndexName(); // TODO : Parameterize
        // Sowmya
        /*
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", indexName))).factory().call();
        }
        */

        // End

        for (String groupByStr : groupByList) {
            //String type = (String) getGroupByType(groupByStr, fieldTypeMap);

            //String indexName = esConfig.getEsIndexName();
            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            String currGroupByTokenFieldType = currGroupByTokenField.type();


            //Determine if the current group by token has a keyword sub field
            if (TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        groupByStr = groupByStr + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            boolean isNested = currGroupByTokenField.isNested();
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByStr);

            if (DATE_STR.equalsIgnoreCase(type)) {
                DateHistogramAggregationBuilder aggBuilder = AggregationBuilders.dateHistogram(groupByStr).field(groupByStr);

                if (interval != null)
                    aggBuilder.dateHistogramInterval(new DateHistogramInterval(interval));
                else
                    aggBuilder.dateHistogramInterval(DateHistogramInterval.YEAR);

                addTimeSort(sortMap, aggBuilder, groupByStr);

                aggregationBuilderList.add(aggBuilder);
            }
            if (isNested && needNestedAgg) {

                //String nestedPath = getNestingPath(groupByStr, null, fieldTypeMap);
                String nestedPath = currGroupByTokenField.nestPath();
                //NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested(groupByStr, groupByStr);

                //NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", "software");
                NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);
                // Sowmya
                AbstractAggregationBuilder filterAgg = null;
                if (filterQb != null) {
                    filterAgg = AggregationBuilders.filter("filtered", filterQb);
                }

                // End
                TermsAggregationBuilder termsAggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                if (limit != null)
                    termsAggBuilder.size(limit.intValue());
                // Sowmya
                if (filterAgg != null) {
                    filterAgg.subAggregation(termsAggBuilder);
                    nestedAggrBuilder.subAggregation(filterAgg);
                } else {
                    nestedAggrBuilder.subAggregation(termsAggBuilder);
                }

                // End
                //nestedAggrBuilder.subAggregation(termsAggBuilder);
                aggregationBuilderList.add(nestedAggrBuilder);
            } else {
                TermsAggregationBuilder aggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                addTermSort(sortMap, aggBuilder, groupByStr);

                if (limit != null)
                    aggBuilder.size(limit.intValue());

                aggregationBuilderList.add(aggBuilder);
            }
        }
        return aggregationBuilderList;
    }


    /**
     * Given a an attribute, appends .keyword if required.
     * TODO : Reuse for group by.
     * @param sortField
     * @return
     */
    private String prePareSortField(String sortField, String indexName) {
        Field esSortField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, sortField);
        String esSortFieldType = esSortField.type();

        if (TEXT_STR.equalsIgnoreCase(esSortFieldType)) {
            Field esSortFieldKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(esSortField.fullName() + ".keyword");
            if (esSortFieldKeywordField != null) {
                String keywordFieldType = esSortFieldKeywordField.type();
                if (KEYWORD_STRING.equalsIgnoreCase(esSortFieldKeywordField.type())) {
                    return sortField + ".keyword";
                }
            }

        }

        return sortField;
    }
    private void addTermSort(LinkedHashMap<String, String> sortMap, TermsAggregationBuilder aggBuilder, String groupByStr) throws ITAMElasticSearchException {
        if (sortMap != null) {
            String order = sortMap.get(groupByStr);

            if (order != null) {
                if (ASC.equalsIgnoreCase(order))
                    aggBuilder.order(Terms.Order.term(true));
                else if (DESC.equalsIgnoreCase(order))
                    aggBuilder.order(Terms.Order.term(false));
                else if (COUNT_ASC.equalsIgnoreCase(order))
                    aggBuilder.order(Terms.Order.count(true));
                else if (COUNT_DESC.equalsIgnoreCase(order))
                    aggBuilder.order(Terms.Order.count(false));
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", order, groupByStr));
            }
        } else {
            aggBuilder.order(Terms.Order.count(false));
        }
    }

    private void addTimeSort(LinkedHashMap<String, String> sortMap, DateHistogramAggregationBuilder aggBuilder, String groupByStr) throws ITAMElasticSearchException {
        if (sortMap != null) {
            String order = sortMap.get(groupByStr);

            if (order != null) {
                if (ASC.equalsIgnoreCase(order))
                    aggBuilder.order(Histogram.Order.KEY_ASC);
                else if (DESC.equalsIgnoreCase(order))
                    aggBuilder.order(Histogram.Order.KEY_DESC);
                else if (COUNT_ASC.equalsIgnoreCase(order))
                    aggBuilder.order(Histogram.Order.COUNT_ASC);
                else if (COUNT_DESC.equalsIgnoreCase(order))
                    aggBuilder.order(Histogram.Order.COUNT_DESC);
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", order, groupByStr));
            }
        } else {
            aggBuilder.order(Histogram.Order.KEY_ASC);
        }
    }

    /**
     * TODO : Add aggs other than terms
     *
     * @param groupByList
     * @param needNestedAgg
     * @param limit
     * @param sortField
     * @param interval
     * @return
     */
    private List<AbstractAggregationBuilder> prepareBiFieldSubAggregations(String filterQuery, List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval) throws Exception {
        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        String outerGrpByField = groupByList.get(0);
        String innerGrpByField = groupByList.get(1);

        log.info("Building aggregations for : outer - [{}] and inner - [{}]", outerGrpByField, innerGrpByField);

        String indexName = esConfig.getEsPSAssetStaticIndexName(); // TODO : Parameterize
        // TODO : Checking only for outer field.
        Field outerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(0));
        boolean isNested = outerGroupByTokenField.isNested();
        String outerGroupByTokenFieldType = outerGroupByTokenField.type();

        Field innerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(1));
        String innerGroupByTokenType = innerGroupByTokenField.type();


        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(outerGroupByTokenFieldType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(outerGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                String keywordFieldType = currGroupByTokenKeywordField.type();
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    outerGrpByField = groupByList.get(0) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(innerGroupByTokenType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(outerGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                String keywordFieldType = currGroupByTokenKeywordField.type();
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    innerGrpByField = groupByList.get(1) + ".keyword";
                }
            }
        }
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", indexName))).factory().call();
        }
        if (isNested && needNestedAgg) {
            log.debug("Building nested aggregation.");
            String nestedPath = outerGroupByTokenField.nestPath();

            NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);

            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter("filtered", queryBuilders.get(0));
            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0)).field(outerGrpByField);
            // Note : Limit is on outer one.
            if (limit != null)
                outerTermsAggBuilder.size(limit.intValue());
            TermsAggregationBuilder innerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(1)).field(innerGrpByField);
            outerTermsAggBuilder.subAggregation(innerTermsAggBuilder);
            filterAgg.subAggregation(outerTermsAggBuilder);
            nestedAggrBuilder.subAggregation(filterAgg);
            aggregationBuilderList.add(nestedAggrBuilder);
        } else {
            /*AggregationBuilder filter = null;
            if (!StringUtils.isEmpty(filterAttr)) {
                filter = AggregationBuilders.filter("filterQ", QueryBuilders.termQuery(filterAttr,filterVal));
            }*/
            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter("outer", queryBuilders.get(0));

            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0)).field(outerGrpByField);
            if (limit != null)
                outerTermsAggBuilder.size(limit.intValue());
            outerTermsAggBuilder.subAggregation(AggregationBuilders.terms(groupByList.get(1)).field(innerGrpByField));
            filterAgg.subAggregation(outerTermsAggBuilder);
            aggregationBuilderList.add(filterAgg);
        }
        return aggregationBuilderList;
    }

    /**
     * TODO : Add aggs other than terms
     *
     * @param groupByList
     * @param needNestedAgg
     * @param limit
     * @param sortField
     * @param interval
     * @return
     */
    private List<AbstractAggregationBuilder> prepareTriFieldSubAggregations(String filterQuery, List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval, String indexName) throws Exception {
        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        String firstGrpByField = groupByList.get(0);
        String secondGrpByField = groupByList.get(1);
        String thirdGrpByField = groupByList.get(2);
        String fourthGrpByField = groupByList.get(3);

        log.info("Building aggregations for : [{}]", groupByList.subList(0, 4));


        // TODO : Checking only for outer field.
        Field firstGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(0));
        String firstGroupByTokenType = firstGroupByTokenField.type();

        Field secondGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(1));
        String secondGroupByTokenType = secondGroupByTokenField.type();

        Field thirdGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(2));
        String thirdGroupByTokenType = thirdGroupByTokenField.type();

        Field fourthGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByList.get(3));
        String fourthGroupByTokenType = fourthGroupByTokenField.type();

        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(firstGroupByTokenType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(firstGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    firstGrpByField = groupByList.get(0) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(secondGroupByTokenType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(secondGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    secondGrpByField = groupByList.get(1) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(thirdGroupByTokenType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(thirdGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    thirdGrpByField = groupByList.get(2) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (TEXT_STR.equalsIgnoreCase(fourthGroupByTokenType)) {
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(fourthGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    fourthGrpByField = groupByList.get(3) + ".keyword";
                }
            }
        }
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", indexName))).factory().call();
        }
        String scriptString = "doc['" + firstGrpByField + "'].value + '#' + doc['" + secondGrpByField + "'].value + '#' + doc['" + thirdGrpByField + "'].value + '#' + doc['" + fourthGrpByField + "'].value";
        TermsAggregationBuilder termsAggregationBuilder = getMultiFieldTermsAggregationBuilder(MULTIFIELD_TERMS_AGGREGATION_NAME, scriptString);
        if (limit != null)
            termsAggregationBuilder.size(limit.intValue());
        termsAggregationBuilder.subAggregation(AggregationBuilders.sum(groupByList.get(4)).field(groupByList.get(4)));
        termsAggregationBuilder.subAggregation(AggregationBuilders.sum(groupByList.get(5)).field(groupByList.get(5)));
        aggregationBuilderList.add(termsAggregationBuilder);
        return aggregationBuilderList;
    }

    /**
     * Scroll search
     *
     * @param elasticScrollRequest Scroll request consisting of Filter, Sort, Size and KeepAlive information
     * @param type                 Index type
     * @param schemaIndex          Name of the index to read schema (mapping) from
     * @param indices              Indices to be scrolled
     * @return ElasticResult consisting of count map, data list and scroll id for subsequent scroll search.
     * @throws ITAMElasticSearchException
     */
    public ElasticResult scrollSearch(ElasticScrollRequest elasticScrollRequest, String type, String schemaIndex, String... indices) {
        try {
            return executeSearchRequest(elasticScrollRequest.getFilter(), 0, elasticScrollRequest.getSize(), elasticScrollRequest.getKeepAlive(), elasticScrollRequest.getSortParam(), type, schemaIndex, indices);
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }

    /**
     * @param scrollId  - Scroll Id
     * @param keepAlive - timevalue in seconds for Scroll request
     * @return ITAMElasticSearchException consisting of count map, data list and scroll id for subsequent scroll search.
     * @throws ITAMElasticSearchException
     */
    public ElasticResult scrollSearch(String scrollId, long keepAlive) {
        if (Strings.isEmpty(scrollId)) {
            return new ElasticResult();
        }
        try {
            SearchResponse searchResponse;
            try {
                searchResponse = client.prepareSearchScroll(scrollId).setScroll(TimeValue.timeValueSeconds(keepAlive > 0 ? keepAlive : 60)).execute().get();
            } catch (Exception e) {
                throw new ITAMElasticSearchException("ElasticSearch scroll search failed due to:" + e.getMessage(), e);
            }

            ElasticResult elasticResult = new ElasticResult();

            SearchHits searchHits = searchResponse.getHits();
            if (searchHits != null) {
                elasticResult.setTotalCount(searchHits.totalHits());
                elasticResult.setScrollId(searchResponse.getScrollId());

                SearchHit[] searchHitArray = searchHits.getHits();
                if (searchHitArray != null) {
                    LinkedList<Map<String, Object>> dataList = new LinkedList<>();
                    for (SearchHit searchHit : searchHitArray) {
                        Map<String, Object> sourceMap = searchHit.getSource();
                        sourceMap.put(ID, searchHit.getId());
                        dataList.add(sourceMap);
                    }
                    elasticResult.setData(dataList);
                } else {
                    elasticResult.setData(new LinkedList<>());
                }
            }
            return elasticResult;
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }

    /**
     * Clear the scroll session
     *
     * @param scrollIds - scroll ids to be cleared.
     */
    public void clearScrollSession(List<String> scrollIds) {
        if (scrollIds.isEmpty()) {
            return;
        }
        try {
            client.prepareClearScroll().setScrollIds(scrollIds).execute().get();
        } catch (Exception e) {
            throw new ITAMElasticSearchException("ElasticSearch clear scroll failed due to:" + e.getMessage(), e);
        }
    }


    /**
     * Pagination search
     *
     * @param request Filter, Sort, PageNumber and PageSize information
     * @param type    Index Type
     * @param indices Index names
     * @return ElasticResult count and elastic documents
     * @throws ITAMElasticSearchException
     */
    public ESAssetIdsSearchResult paginationSearchForIds(ElasticPaginationRequest request, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {
        try {
            return paginationSearchForIds(request.getFilter(), request.getPageNumber(), request.getPageSize(), -1, request.getSortParam(), type, staticIndex, indices);
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }

    /**
     * TODO : Rename : so as to remove asset-specific names.
     *
     * @param filterQuery
     * @param pageNumber
     * @param pageSize
     * @param sortParam
     * @param type
     * @param staticIndex
     *@param indices  @return
             * @throws ITAMElasticSearchException
     */
    private ESAssetIdsSearchResult paginationSearchForIds(String filterQuery, int pageNumber, int pageSize, long keepAlive, String sortParam, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {


        log.debug("Preparing SearchRequestBuilder");
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        if (filterQuery == null || filterQuery.isEmpty()) {
            log.debug("No filter provided. Building 'match_all' query.");
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {

            List<QueryBuilder> builders;
            try {


                //builders = (List)((ParsedQuery)qqlInterpreter.parse(filterQuery)).factory().call();
                builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", staticIndex))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            } catch (Exception e) {
                throw new ITAMElasticSearchException(QQLValidationError.QQL_INVALID_FILTER_EXCEPTION, e.getMessage(), e);
            }
        }

        //searchRequestBuilder.setFrom(pageNumber * pageSize);
        //searchRequestBuilder.setSize(pageSize);

        if (keepAlive > -1) {
            searchRequestBuilder.setScroll(new Scroll(TimeValue.timeValueSeconds(keepAlive > 0 ? keepAlive : 60)));
        } else {
            searchRequestBuilder.setFrom(pageNumber * pageSize);
        }

        if (pageSize > 0) {
            searchRequestBuilder.setSize(pageSize);
        }

        //searchRequestBuilder.setFetchSource(false);
        //searchRequestBuilder.setFetchSource(new String[]{"leAssetId"}, null);
        searchRequestBuilder.setFetchSource(ES_ASSETUUID_PROPERTY_NAME, null);
        // TODO : Refactor
        if (sortParam != null) {
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sortParam);
            log.debug("sort parameter map : {}", sortParamMap);
            Iterator<String> iterator = sortParamMap.keySet().iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                if (ASC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, staticIndex), SortOrder.ASC);
                else if (DESC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, staticIndex), SortOrder.DESC);
                else
                    throw new ITAMElasticSearchException(QQLValidationError.QQL_INVALID_SORT_PARAM_EXCEPTION, String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
            }
        }

        SearchResponse searchResponse;
        log.info("Firing query : {} " + searchRequestBuilder);
        try {
            Instant startESTime = Instant.now();
            searchResponse = searchRequestBuilder.execute().get();
            Instant finishESTime = Instant.now();
            long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
            log.info("ES paginationSearchForIds query took: " + timeElapsed + " ms.");
        } catch (Exception e) {
            monitoringConfig.getEsReadExceptionMeter().mark();
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
        }

        // TODO : Rename : elasticIdsResult
        ESAssetIdsSearchResult elasticIdsResult = new ESAssetIdsSearchResult();

        log.debug("ES query returned response : {}", searchResponse); // TODO : check readable?
        SearchHits searchHits = searchResponse.getHits();

        if (searchHits != null) {
            log.info("ES query returned successfully.");
            elasticIdsResult.setScrollId(searchResponse.getScrollId());
            long totalCount = searchHits.getTotalHits();
            log.info("Total hits count : {}", totalCount);
            elasticIdsResult.setTotalCount(totalCount);

            SearchHit[] searchHitArray = searchHits.getHits();
            if (searchHitArray != null) {
                for (SearchHit searchHit : searchHitArray) {
                    Map<String, Object> sourceMap = searchHit.getSource();
                    // TODO : Revisit
                    String assetUUID = sourceMap.get(ES_ASSETUUID_PROPERTY_NAME).toString();
                    elasticIdsResult.getIds().add(assetUUID);
                }
            }
        }

        log.debug("List of matching IDs : {}", elasticIdsResult.getIds());
        return elasticIdsResult;
    }



    public String readCustomerUUIDForCustId(ElasticPaginationRequest request) {
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(request.getFilter()).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        if (request.getFilter() == null || request.getFilter().isEmpty()) {
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {
            // Using Aggregation

            List<QueryBuilder> builders;
            try {

                String indexName = esConfig.getEsPSAssetStaticIndexName();

                //builders = (List)((ParsedQuery)qqlInterpreter.parse(filterQuery)).factory().call();
                builders = (List) ((ParsedQuery) qqlInterpreter.parse(request.getFilter(), ImmutableMap.of("platform.entityClass", indexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            } catch (Exception e) {
                throw new ITAMElasticSearchException("Invalid filter:" + e.getMessage(), e);
            }
        }

        //searchRequestBuilder.setFrom(pageNumber * pageSize);
        //searchRequestBuilder.setSize(pageSize);

        searchRequestBuilder.setFrom(request.getPageNumber() * request.getPageSize());

        if (request.getPageSize() > 0) {
            searchRequestBuilder.setSize(request.getPageSize());
        }

        SearchResponse searchResponse;
        log.info("Firing query : " + searchRequestBuilder);
        try {
            Instant startESTime = Instant.now();
            searchResponse = searchRequestBuilder.execute().get();
            Instant finishESTime = Instant.now();
            long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
            log.info("ES readCustomerUUIDForCustId took: " + timeElapsed + " ms.");
            log.debug("ES query returned response : {}", searchResponse);
        } catch (Exception e) {
            monitoringConfig.getEsReadExceptionMeter().mark();
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
        }

        ESAssetIdsSearchResult elasticResult = new ESAssetIdsSearchResult();

        SearchHits searchHits = searchResponse.getHits();

        if (searchHits != null) {
            elasticResult.setScrollId(searchResponse.getScrollId());
            elasticResult.setTotalCount(searchHits.totalHits());


            SearchHit[] searchHitArray = searchHits.getHits();
            if (searchHitArray != null) {
                for (SearchHit searchHit : searchHitArray) {
                    Map<String, Object> sourceMap = searchHit.getSource();
                    return (String) sourceMap.get(ES_CUSTOMERID_PROPERTY_NAME);

                }

            }
        }

        return "-1";
    }
}
