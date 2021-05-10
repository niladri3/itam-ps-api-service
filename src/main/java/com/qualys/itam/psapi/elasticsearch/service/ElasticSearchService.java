package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.base.Optional;
import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.ParsedQuery;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.schema.Field;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.elasticsearch.search.SearchQuery;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.elasticsearch.service.SearchQueryService;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.ElasticConstants;
import com.qualys.itam.psapi.elasticsearch.GroupByType;
import com.qualys.itam.psapi.elasticsearch.code.ElasticSearchErrorCode;
import com.qualys.itam.psapi.elasticsearch.code.QQLValidationError;
import com.qualys.itam.psapi.elasticsearch.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.request.DateHistogramESRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticScrollRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ESAssetIdsSearchResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticBiFieldGroupByResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.elasticsearch.util.ElasticSearchUtil;
import com.qualys.itam.psapi.provider.QueryProvider;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.TrafficSearchResponse;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.service.GroupBYOperation;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.ArrayUtils;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.common.Strings;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.common.xcontent.ToXContent;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.*;
import org.elasticsearch.search.aggregations.bucket.MultiBucketsAggregation;
import org.elasticsearch.search.aggregations.bucket.filter.Filter;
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
import org.elasticsearch.search.aggregations.metrics.max.Max;
import org.elasticsearch.search.aggregations.metrics.max.MaxAggregationBuilder;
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
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ElasticSearchService extends AbstractElasticService {



    @Autowired
    private ElasticSearchUtil elasticSearchUtil;

    @Value("${elasticsearch.traffic.static.index.name:itam-traffic-idx1-v1}")
    private String esTrafficIndexName;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    private ElasticSearchFactory esFactory;

    @Autowired
    private QueryProvider queryProvider;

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
    public ElasticResult search(ElasticSearchRequest elasticSearchRequest, String type, String schemaIndex, String[] sourceFields,String... indexName) throws ITAMElasticSearchException {

        try {
            //return paginationSearch(elasticSearchRequest.getFilter(), 0, 10, null, type, indexName);
            return executeSearchRequest(elasticSearchRequest.getFilter(), 0, 10, -1, null, type, schemaIndex, sourceFields,null,indexName);
        } catch (ITAMElasticSearchException e) {
            throw e;
        }
    }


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
            return executeSearchRequest(request.getFilter(), request.getPageNumber(), request.getPageSize(), -1, request.getSortParam(), type, schemaIndex,sourceFields,
                    customNamedQueryBuilders,indices);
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
                                               QueryBuilder customNamedQueryBuilders,String... indices) throws ITAMElasticSearchException {

        log.debug("Preparing SearchRequestBuilder for indices : [{}]", indices);
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                setIndicesOptions(IndicesOptions.fromOptions
                        (true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);//TODO: Why esConfig.getEsTrafficType() is used instead type, which is being passed

        if (((filterQuery == null || filterQuery.isEmpty()) && (customNamedQueryBuilders==null))) {
            log.debug("No filter provided. Building 'match_all' query.");
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {
            // Using Aggregation
            List<QueryBuilder> builders=null;
            try {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                if(!StringUtils.isEmpty(filterQuery))
                  builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, esConfig.qqlParserContext(type).getCtx())).factory().call();

                BoolQueryBuilder boolQueryBuilder=QueryBuilders.boolQuery();

                if(customNamedQueryBuilders!=null) {//wrap qql builder with custom named query builder
                    boolQueryBuilder.should(customNamedQueryBuilders);
                    if(builders!=null){
                        builders.forEach(boolQueryBuilder::should);
                       // boolQueryBuilder.minimumShouldMatch(2).boost(1).adjustPureNegative(true).disableCoord(false);
                        boolQueryBuilder.minimumShouldMatch(2).boost(1).adjustPureNegative(true);
                    }else {
                       // boolQueryBuilder.minimumShouldMatch(1).boost(1).adjustPureNegative(true).disableCoord(false);
                        boolQueryBuilder.minimumShouldMatch(1).boost(1).adjustPureNegative(true);
                    }
                    searchRequestBuilder.setQuery(boolQueryBuilder);
                }else {
                    if(builders!=null)
                        builders.forEach(searchRequestBuilder::setQuery);
                }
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
                if (ElasticConstants.ASC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.ASC);
                else if (ElasticConstants.DESC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.DESC);
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
            }
        }
        if(!ArrayUtils.isEmpty(sourceFields)){
            searchRequestBuilder.setFetchSource(sourceFields,null);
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
            log.error("Es execution failed in method executeSearchRequest for query : [{}] and exception is  ",searchRequestBuilder, e);
            monitoringConfig.getEsExceptionTagCounter().increment("trafficVolumeApi");
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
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


    /**
     * Get document count after applying filter and group by fields.
     *
     * @param elasticSearchRequest Search request
     * @param type                 Index Type
     * @param indices              List of indexes to be scanned
     * @return ElasticResult containing count map and data list
     * @throws ITAMElasticSearchException
     */
    public ElasticResult countQuery(String customerUUID,ElasticSearchRequest elasticSearchRequest, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {
        ElasticResult elasticResult = new ElasticResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }

            IndexSearchKey mappingIndex = IndexSearchKey.ofIndex(esConfig.getEsIndexName(), esConfig.getEsIndexDocumentType(), esConfig.getEsIndexDocumentType());

            if (elasticSearchRequest.getFilter() != null) {

                SearchQuery searchQuery = SearchQuery.builder().qqlQuery(elasticSearchRequest.getFilter()).build();

                SearchQueryService service = esFactory.getSearchQueryService();

                QueryBuilder builder = service.retrieveSearchBuilder(searchQuery, esConfig.getEsPSAssetDocumentType(), esConfig.getIndexKeyMap(), null, null);


                /*QqlInterpreter qqlInterpreter = getQQLInterpreter();

                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx())).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);*/

                if (builder != null)
                    searchRequestBuilder.setQuery(builder);
            }

            if (elasticSearchRequest.getGroupByList() != null && elasticSearchRequest.getGroupByList().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareGroupBy(mappingIndex, elasticSearchRequest.getGroupByList(),
                        elasticSearchRequest.isNeedNestedTotalCount(),elasticSearchRequest.isBucketCountRequired(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);
                searchRequestBuilder.setSize(0);

                log.info("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    Instant startESTime = Instant.now();
                    long processingStartTime = System.nanoTime();
                    response = searchRequestBuilder.execute().actionGet();
                    long processingTime = System.nanoTime() - processingStartTime;
                    monitoringConfig.getGroupByAssetInfoAndCountApiTagEsTimer().record(String.valueOf(elasticSearchRequest.getGroupByList()),processingTime);
                    Instant finishESTime = Instant.now();
                    long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                    log.info("ES countQuery took: " + timeElapsed + " ms.");
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    log.error("Es execution failed in method countQuery for query : [{}] and exception is  ",searchRequestBuilder, e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
                if(response.getHits().getTotalHits() != 0) {
                    aggregationMap = response.getAggregations().getAsMap();
                }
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
                                if (elasticSearchRequest.isBucketCountRequired() && internalAggregations.get(nestedSubAggrKey) instanceof Cardinality) {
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
                            if (elasticSearchRequest.isBucketCountRequired() && aggregation instanceof Cardinality) {
                                Cardinality cardinality = (Cardinality) aggregation;
                                // Set bucket count
                                elasticResult.setBucketCount(cardinality.getValue());
                            }
                        }
                    }

                }
            } else {
                try {
                    long processingStartTime = System.nanoTime();
                    SearchResponse response = searchRequestBuilder.execute().actionGet();
                    long processingTime = System.nanoTime() - processingStartTime;
                    monitoringConfig.getGroupByAssetInfoAndCountApiTagEsTimer().record(Constants.UNDERSCORE_BLANK_STR, processingTime);
                    // TODO : if(elasticSearchRequest.isNestedTotalCount())
                    // elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().totalHits());
                    elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().getTotalHits());
                    // Set total count
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }catch (Exception e){
                    log.error("Es execution failed in method countQuery in else part for query : [{}] and exception is  ",searchRequestBuilder, e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
            }
        } catch (ITAMElasticSearchException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error occurred while executing ES count query " ,e);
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

            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);

            String indexName = indices[0]; // TODO : esConfig.getEsIndexName();?

            if (elasticSearchRequest.getFilter() != null) {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), esConfig.qqlParserContext(type).getCtx())).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (elasticSearchRequest.getGroupByQueryList() != null && elasticSearchRequest.getGroupByQueryList().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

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
                    log.error("Es execution failed in method countQueryForDiffAggTypes for query : [{}] and exception is  ",searchRequestBuilder, e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!elasticSearchRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
                if(response.getHits().getTotalHits() != 0) {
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
                    elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().getTotalHits());
                    // Set total count
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }catch (Exception e){
                    log.error("Es execution failed in method countQueryForDiffAggTypes in elase part for query : [{}] and exception is  ",searchRequestBuilder, e);
                    monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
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
            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(esConfig.getEsIndexDocumentType());

            if (dateHistogramESRequest.getFilter() != null) {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(dateHistogramESRequest.getFilter(), ImmutableMap.of("platform.entityClass", esTrafficIndexName))).factory().call();

                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            if (dateHistogramESRequest.getAggFields() != null && dateHistogramESRequest.getAggFields().size() > 0) {
                //Map<String, Object> fieldMap = getFieldMapping(indices);

                List<AbstractAggregationBuilder> aggregationBuilderList = prepareDateHistogramGroupBy(dateHistogramESRequest.getDateField(), dateHistogramESRequest.getAggFields(),
                        dateHistogramESRequest.isNeedNestedTotalCount(), dateHistogramESRequest.getLimit(), dateHistogramESRequest.getSort(), dateHistogramESRequest.getInterval(), mappingIndex);

                aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);

                searchRequestBuilder.setFetchSource(false);

                log.debug("Firing query : " + searchRequestBuilder);

                SearchResponse response = null;
                try {
                    response = searchRequestBuilder.execute().actionGet();
                    log.debug("ES query returned response : {}", response); // TODO : check readable?
                } catch (Exception e) {
                    monitoringConfig.getEsExceptionCounter().increment();
                    throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
                }
                if (!dateHistogramESRequest.isNeedNestedTotalCount()) {
                    elasticResult.setTotalCount(response.getHits().getTotalHits());
                }

                Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
                if(response.getHits().getTotalHits() != 0) {
                    aggregationMap = response.getAggregations().getAsMap();
                }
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
                elasticResult.getCount().put(ElasticResult.COUNT, response.getHits().getTotalHits());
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
   /* public ElasticResult countQueryOld(ElasticSearchRequest elasticSearchRequest, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {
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
                        elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval(), staticIndex);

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

                Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
                if(response.getHits().getTotalHits() != 0) {
                    aggregationMap = response.getAggregations().getAsMap();
                }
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
    }*/


    public List<GenericGroupByIdResponseEntry> countQueryWithTriFieldSubAggs(ElasticSearchRequest elasticSearchRequest, String type, String... indices) throws ITAMElasticSearchException {
        List<GenericGroupByIdResponseEntry> result = new ArrayList<>();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = indices[0];
            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(type);

            if (elasticSearchRequest.getFilter() != null) {
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), esConfig.qqlParserContext(esConfig.getEsTrafficType()).getCtx())).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);
            }

            List<AbstractAggregationBuilder> aggregationBuilderList = prepareTriFieldSubAggregations(elasticSearchRequest.getFilter(), elasticSearchRequest.getGroupByList(),
                    elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), elasticSearchRequest.getSort(), elasticSearchRequest.getInterval(), mappingIndex);

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);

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
                log.error("Es execution failed in method countQueryWithTriFieldSubAggs for query : [{}] and exception is  ",searchRequestBuilder, e);
                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }

            Map<String, Aggregation> aggregationMap = new HashMap<String, Aggregation>();
            if(response.getHits().getTotalHits() != 0) {
                aggregationMap = response.getAggregations().getAsMap();
            }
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
                fieldMap.put(termsFields.get(i), splitKeys[i].equals("null") ? null : splitKeys[i]);
            }
            Sum first = (Sum) bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(4));
            fieldMap.put(elasticSearchRequest.getGroupByList().get(4), "" + Double.valueOf(first.getValue()).longValue());
            Sum second = (Sum) bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(5));
            fieldMap.put(elasticSearchRequest.getGroupByList().get(5), "" + Double.valueOf(second.getValue()).longValue());
            fieldMap.put("total", "" + Double.valueOf(first.getValue() + second.getValue()).longValue());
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

    private List<AbstractAggregationBuilder> prepareGroupBy(IndexSearchKey indexName, List<String> groupByList, boolean needNestedAgg, boolean needBucketCount, Number limit, String sortField, String interval) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);
        // If limit value is the default (i.e. not explicitely set), set termsSize to TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE
        // int termsSize = ElasticConstants.DEFAULT_LIMIT.equals(limit) ? ElasticConstants.TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE : limit.intValue();

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }

        for (String groupByStr : groupByList) {
            //String type = (String) getGroupByType(groupByStr, fieldTypeMap);

            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]",indexName,groupByStr, currGroupByTokenField);
            String currGroupByTokenFieldType = currGroupByTokenField.type();

            //Determine if the current group by token has a keyword sub field
            if (ElasticConstants.TEXT_STR.equalsIgnoreCase(currGroupByTokenFieldType)) {
               // Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(currGroupByTokenField.fullName() + ".keyword");
                Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, currGroupByTokenField.fullName() + ".keyword");

                if (currGroupByTokenKeywordField != null) {
                    String keywordFieldType = currGroupByTokenKeywordField.type();
                    if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                        groupByStr = groupByStr + ".keyword";
                    }
                }

            }

            //Find out if the current groupByString is part of a nested document
            currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByStr);
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]",indexName,groupByStr, currGroupByTokenField);
            boolean isNested = currGroupByTokenField.isNested();
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByStr);

            if (ElasticConstants.DATE_STR.equalsIgnoreCase(type)) {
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

                // TODO : Revisit for nested aggs? Should we recalculate termsSize?

                if (needBucketCount) {
                    termsAggBuilder.size(esConfig.getGroupByListPageTermsMaxSize());
                } else {
                    termsAggBuilder.size(esConfig.getAssetLeftFilterTermsMaxSize());
                }
                nestedAggrBuilder.subAggregation(termsAggBuilder);
                if(needBucketCount) {
                    nestedAggrBuilder.subAggregation(getCardinalityAggregationBuilder(groupByStr + ElasticConstants.TOTAL_COUNT_AGGREGATION_SUFFIX, groupByStr));
                }
                aggregationBuilderList.add(nestedAggrBuilder);
            } else {
                TermsAggregationBuilder aggBuilder = AggregationBuilders.terms(groupByStr).field(groupByStr);
                addTermSort(sortMap, aggBuilder, groupByStr);

                if (needBucketCount) {
                    aggBuilder.size(esConfig.getGroupByListPageTermsMaxSize());
                    aggregationBuilderList.add(getCardinalityAggregationBuilder(groupByStr + ElasticConstants.TOTAL_COUNT_AGGREGATION_SUFFIX, groupByStr));
                } else {
                    aggBuilder.size(esConfig.getAssetLeftFilterTermsMaxSize());
                }
                aggregationBuilderList.add(aggBuilder);
            }
        }
        return aggregationBuilderList;
    }
    private List<AbstractAggregationBuilder> prepareDiffAggTypes(List<GroupByQuery> groupByList, IndexSearchKey indexName) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);



        for (GroupByQuery groupByQuery : groupByList) {
            //String groupBy = groupByQuery.getGroupByField();

            List<GroupByQuery.GroupByField> groupBy =  groupByQuery.getGroupByFields();
            List<String> groupByFieldList = new ArrayList<>();
            String groupByField = groupBy.get(0).getFieldName();

            Field currGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByField);
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]",indexName, groupByField, currGroupByTokenField);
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
            log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]",indexName,groupByField, currGroupByTokenField);
            currGroupByTokenFieldType = currGroupByTokenField.type();
            String type = currGroupByTokenFieldType;

            if (type == null)
                throw new ITAMElasticSearchException("Invalid groupBy field " + groupByQuery);


            switch (groupByQuery.getGroupByFields().get(0).getGroupOperation()) {
                case SUM : SumAggregationBuilder sumAggregationBuilder = AggregationBuilders.sum(groupByField).field(groupByField);
                    aggregationBuilderList.add(sumAggregationBuilder);
                    break;
                case MAX : MaxAggregationBuilder maxAggregationBuilder = AggregationBuilders.max(groupByField)
                        .format("epoch_millis")
                        .field(groupByField);
                    aggregationBuilderList.add(maxAggregationBuilder);
                    break;
                default :  throw new ITAMElasticSearchException("Operation not supported." + groupByQuery.getGroupByFields().get(0).getGroupOperation());
            }
/*
            switch (groupByQuery.getGroupByFields().get(0).getGroupOperation()) {
                case "SUM" : SumAggregationBuilder sumAggregationBuilder = AggregationBuilders.sum(groupByField).field(groupByField);
                    aggregationBuilderList.add(sumAggregationBuilder);
                    break;
                case "MAX" : MaxAggregationBuilder maxAggregationBuilder = AggregationBuilders.max(groupByField)
                        .format("epoch_millis")
                        .field(groupByField);
                    aggregationBuilderList.add(maxAggregationBuilder);
                    break;
                default :  throw new ITAMElasticSearchException("Operation not supported." + groupByQuery.getGroupByFields().get(0).getGroupOperation());
            }
*/



        }
        return aggregationBuilderList;
    }
    private List<AbstractAggregationBuilder> prepareDateHistogramGroupBy(String dateField, Map<String, GroupBYOperation> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval, IndexSearchKey indexName) throws ITAMElasticSearchException {

        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }


        Field dateGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, dateField);
        log.info("Index name is [{}] and group by field is [{}] and current group by token field is [{}]",indexName,dateField, dateGroupByTokenField);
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
        cardinality.precisionThreshold(ElasticConstants.CARDINALITY_PRECISION_THRESHOLD);
        return cardinality;
    }

    private CardinalityAggregationBuilder getMultiFieldCardinalityAggregationBuilder(String aggName, String scriptString) {
        CardinalityAggregationBuilder cardinality = AggregationBuilders
                .cardinality(aggName);
        cardinality.precisionThreshold(ElasticConstants.CARDINALITY_PRECISION_THRESHOLD);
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

    /*private List<AbstractAggregationBuilder> prepareGroupByOld(List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval) throws ITAMElasticSearchException {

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
    }*/


    /**
     * Given a an attribute, appends .keyword if required.
     * TODO : Reuse for group by.
     * @param sortField
     * @return
     */
    private String prePareSortField(String sortField, IndexSearchKey indexName) {
        Field esSortField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, sortField);
        String esSortFieldType = esSortField.type();

        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(esSortFieldType)) {
            //Field esSortFieldKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(esSortField.fullName() + ".keyword");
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
    private void addTermSort(LinkedHashMap<String, String> sortMap, TermsAggregationBuilder aggBuilder, String groupByStr) throws ITAMElasticSearchException {

        if (sortMap != null) {
            String order = ElasticConstants.DESC;
            boolean sortTokenFound = false;

            if (sortMap.containsKey(ElasticConstants.COUNT)) {
                order = sortMap.get(ElasticConstants.COUNT);
                sortTokenFound = true;
                if (ElasticConstants.ASC.equalsIgnoreCase(order)) {
                    //TODO need to revisit and uncomment the code and do the need ful
                    //aggBuilder.order(Terms.Order.count(true));

                } else if (ElasticConstants.DESC.equalsIgnoreCase(order)) {
                    //TODO need to revisit and uncomment the code and do the need ful
                   // aggBuilder.order(Terms.Order.count(false));
                } else {
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", order, groupByStr));
                }
            } else {
                Iterator<String> iterator = sortMap.keySet().iterator();
                while (iterator.hasNext()) {
                    String key = iterator.next();
                    if ( (key.equalsIgnoreCase((groupByStr))) || (groupByStr.equalsIgnoreCase(key + "." + Constants.KEYWORD_STRING)) ) {
                        // sortkey matches group by token
                        sortTokenFound = true;
                        order = sortMap.get(key);
                        if (ElasticConstants.ASC.equalsIgnoreCase(order)) {
                           // aggBuilder.order(Terms.Order.term(true));
                        } else if (ElasticConstants.DESC.equalsIgnoreCase(order)) {
                           // aggBuilder.order(Terms.Order.term(false));
                        } else {
                            throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", order, groupByStr));
                        }
                    }
                }
            }
            if (sortTokenFound == false) {
               // aggBuilder.order(Terms.Order.count(false));
            }
        } else {
            //aggBuilder.order(Terms.Order.count(false));
        }

    }

    private void addTimeSort(LinkedHashMap<String, String> sortMap, DateHistogramAggregationBuilder aggBuilder, String groupByStr) throws ITAMElasticSearchException {
        if (sortMap != null) {
            String order = sortMap.get(groupByStr);

            if (order != null) {
                if (ElasticConstants.ASC.equalsIgnoreCase(order))
                    //aggBuilder.order(Histogram.Order.KEY_ASC);
                     aggBuilder.order(BucketOrder.key(true));
                else if (ElasticConstants.DESC.equalsIgnoreCase(order))
                    //aggBuilder.order(Histogram.Order.KEY_DESC);
                    aggBuilder.order(BucketOrder.key(false));
                else if (ElasticConstants.COUNT_ASC.equalsIgnoreCase(order))
                   // aggBuilder.order(Histogram.Order.COUNT_ASC);
                    aggBuilder.order(BucketOrder.count(true));
                else if (ElasticConstants.COUNT_DESC.equalsIgnoreCase(order))
                    //aggBuilder.order(Histogram.Order.COUNT_DESC);
                    aggBuilder.order(BucketOrder.count(false));
                else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", order, groupByStr));
            }
        } else {
            //aggBuilder.order(Histogram.Order.KEY_ASC);
              aggBuilder.order(BucketOrder.key(true));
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
    private List<AbstractAggregationBuilder> prepareTriFieldSubAggregations(String filterQuery, List<String> groupByList, boolean needNestedAgg, Number limit, String sortField, String interval, IndexSearchKey indexName) throws Exception {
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
        String fourthGroupByTokenType = fourthGroupByTokenField!=null?fourthGroupByTokenField.type():"";

        //Determine if the current group by token has a keyword sub field
        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(firstGroupByTokenType)) {
            //Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(firstGroupByTokenField.fullName() + ".keyword");
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, firstGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    firstGrpByField = groupByList.get(0) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(secondGroupByTokenType)) {
            //Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(secondGroupByTokenField.fullName() + ".keyword");
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, firstGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    secondGrpByField = groupByList.get(1) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(thirdGroupByTokenType)) {
           // Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(thirdGroupByTokenField.fullName() + ".keyword");
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, firstGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    thirdGrpByField = groupByList.get(2) + ".keyword";
                }
            }
        }
        //Determine if the current group by token has a keyword sub field
        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(fourthGroupByTokenType)) {
            //Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(fourthGroupByTokenField.fullName() + ".keyword");
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, firstGroupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(currGroupByTokenKeywordField.type())) {
                    fourthGrpByField = groupByList.get(3) + ".keyword";
                }
            }
        }
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            QqlInterpreter qqlInterpreter = getQQLInterpreter();
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, esConfig.qqlParserContext(esConfig.getEsTrafficType()).getCtx())).factory().call();
        }
        String scriptString = "doc['" + firstGrpByField + "'].value + '#' + doc['" + secondGrpByField + "'].value + '#' + doc['" + thirdGrpByField + "'].value + '#' + doc['" + fourthGrpByField + "'].value";
        TermsAggregationBuilder termsAggregationBuilder = getMultiFieldTermsAggregationBuilder(ElasticConstants.MULTIFIELD_TERMS_AGGREGATION_NAME, scriptString);
        // TODO : Revisit
        termsAggregationBuilder.size(esConfig.getGroupByListPageTermsMaxSize());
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
    public ElasticResult scrollSearch(ElasticScrollRequest elasticScrollRequest, String type, String schemaIndex, String[] sourceFields,String... indices) {
        try {
            return executeSearchRequest(elasticScrollRequest.getFilter(), 0, elasticScrollRequest.getSize(), elasticScrollRequest.getKeepAlive(), elasticScrollRequest.getSortParam(), type, schemaIndex, sourceFields,null,indices);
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
                elasticResult.setTotalCount(searchHits.getTotalHits());
                elasticResult.setScrollId(searchResponse.getScrollId());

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
    public ESAssetIdsSearchResult paginationSearchForIds(String customerUUID,ElasticPaginationRequest request, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {
        try {
            return paginationSearchForIds(customerUUID,request.getFilter(), request.getPageNumber(), request.getPageSize(), -1, request.getSortParam(), type, staticIndex, indices);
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
    private ESAssetIdsSearchResult paginationSearchForIds(String customerUUID,String filterQuery, int pageNumber, int pageSize, long keepAlive, String sortParam, String type, String staticIndex, String... indices) throws ITAMElasticSearchException {


        log.debug("Preparing SearchRequestBuilder");
        SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
        if (type != null) {
            searchRequestBuilder.setTypes(type);
        }

        IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(esConfig.getEsIndexDocumentType());

        if (filterQuery == null || filterQuery.isEmpty()) {
            log.debug("No filter provided. Building 'match_all' query.");
            searchRequestBuilder.setQuery(QueryBuilders.matchAllQuery());
        } else {

            SearchQuery searchQuery = SearchQuery.builder().qqlQuery(filterQuery).offset((pageNumber * pageSize)).limit(pageSize).build();
            List<QueryBuilder> builders;
            try {


                //builders = (List)((ParsedQuery)qqlInterpreter.parse(filterQuery)).factory().call();
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                SearchQueryService service = esFactory.getSearchQueryService();
               // builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", staticIndex))).factory().call();
               QueryBuilder builder1 =  service.retrieveSearchBuilder(searchQuery, esConfig.getEsPSAssetDocumentType(), esConfig.getIndexKeyMap(), queryProvider.getFilterComposerForTagExpansion(customerUUID), null);

                searchRequestBuilder.setQuery(builder1);

                /*if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);*/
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
        searchRequestBuilder.setFetchSource(ElasticConstants.ES_ASSETUUID_PROPERTY_NAME, null);
        // TODO : Refactor
        if (sortParam != null) {
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sortParam);
            log.debug("sort parameter map : {}", sortParamMap);
            Iterator<String> iterator = sortParamMap.keySet().iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                if (ElasticConstants.ASC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.ASC);
                else if (ElasticConstants.DESC.equalsIgnoreCase(sortParamMap.get(key)))
                    searchRequestBuilder.addSort(prePareSortField(key, mappingIndex), SortOrder.DESC);
                else
                    throw new ITAMElasticSearchException(QQLValidationError.QQL_INVALID_SORT_PARAM_EXCEPTION, String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
            }
        }

        SearchResponse searchResponse;
        log.info("Firing query : {} " + searchRequestBuilder);
        try {
            Instant startESTime = Instant.now();
            long processingStartTime = System.nanoTime();
            searchResponse = searchRequestBuilder.execute().get();
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getItamPsAssetApiEsTimer().record(processingTime, TimeUnit.NANOSECONDS);
            Instant finishESTime = Instant.now();
            long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
            log.info("ES paginationSearchForIds query took: " + timeElapsed + " ms.");
        } catch (Exception e) {
            log.error("Es execution failed in method paginationSearchForIds for query : [{}] and exception ",searchRequestBuilder,e);
            monitoringConfig.getEsExceptionCounter().increment();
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
                    Map<String, Object> sourceMap = searchHit.getSourceAsMap();
                    // TODO : Revisit
                    String assetUUID = sourceMap.get(ElasticConstants.ES_ASSETUUID_PROPERTY_NAME).toString();
                    elasticIdsResult.getIds().add(assetUUID);
                }
            }
        }

        log.debug("List of matching IDs : {}", elasticIdsResult.getIds());
        return elasticIdsResult;
    }



    private void readBiFieldAggregations(ElasticSearchRequest elasticSearchRequest, Terms outerTermsAgg, String innerAggType, ElasticBiFieldGroupByResult result) {
        int bucketCount = 0;
        List<SubGroupByResponseEntry> responseEntries = new ArrayList<>();
        // Get the buckets
        List<? extends Terms.Bucket> buckets = outerTermsAgg.getBuckets();
        if (CollectionUtils.isEmpty(buckets)) {
            result.setCount(responseEntries);
            result.setBucketCount(bucketCount);
            return;
        }

        for (Terms.Bucket bucket : buckets) {
            SubGroupByResponseEntry outerEntry = new SubGroupByResponseEntry();
            outerEntry.setFields(bucket.getKeyAsString());
            outerEntry.setCount(bucket.getDocCount());

            List<SubGroupByResponseEntry> innerList = new ArrayList<>();
            if (GroupByType.forType(innerAggType).equals(GroupByType.COUNT)) {
                Terms innerTerms = bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(1));

                List<? extends Terms.Bucket> innerBuckets = innerTerms.getBuckets();

                if (CollectionUtils.isEmpty(innerBuckets)) {
                    bucketCount += 1;
                } else {
                    bucketCount += innerBuckets.size();
                    for (Terms.Bucket innerBucket : innerBuckets) {
                        SubGroupByResponseEntry innerEntry = new SubGroupByResponseEntry();
                        innerEntry.setFields(innerBucket.getKeyAsString());
                        innerEntry.setCount(innerBucket.getDocCount());
                        innerList.add(innerEntry);
                    }
                }
            } else if (GroupByType.forType(innerAggType).equals(GroupByType.DISTINCT)) {
                bucketCount += 1;
                Cardinality cardinality = bucket.getAggregations().get(elasticSearchRequest.getGroupByList().get(1));
                SubGroupByResponseEntry innerEntry = new SubGroupByResponseEntry();
                innerEntry.setFields(elasticSearchRequest.getGroupByList().get(1));
                innerEntry.setCount(cardinality.getValue());
                innerList.add(innerEntry);
            }

            outerEntry.setSubFields(innerList);
            responseEntries.add(outerEntry);
        }
        result.setCount(responseEntries);
        result.setBucketCount(bucketCount);
        log.debug("bucketCount : {}", bucketCount);
    }

    public ElasticBiFieldGroupByResult countQueryWithSubAggsOpenPorts(String customerUUID, ElasticSearchRequest elasticSearchRequest, String filter, String outerAggType, String innerAggType, String type, IndexSearchKey mappingIndex, String... indices) throws ITAMElasticSearchException {
        ElasticBiFieldGroupByResult result = new ElasticBiFieldGroupByResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }
            String indexName = esConfig.getEsIndexName();
            if (elasticSearchRequest.getFilter() != null) {

                SearchQueryService service = esFactory.getSearchQueryService();
                SearchQuery searchQuery = SearchQuery.builder().qqlQuery(elasticSearchRequest.getFilter()).build();
                QueryBuilder builder1 = service.retrieveSearchBuilder(searchQuery, esConfig.getEsIndexDocumentType(), esConfig.getIndexKeyMap(), queryProvider.getFilterComposerForTagExpansion(customerUUID), null);
                searchRequestBuilder.setQuery(builder1);

               /* QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(),esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx())).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);*/
            }

            List<AbstractAggregationBuilder> aggregationBuilderList = prepareBiFieldSubAggregationsOpenPorts(mappingIndex, elasticSearchRequest.getFilter(), elasticSearchRequest.getGroupByList(),
                    elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), outerAggType, innerAggType, elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);

            log.info("Firing query : {} " + searchRequestBuilder);
            SearchResponse response = null;
            try {
                Instant startESTime = Instant.now();
                long processingStartTime = System.nanoTime();
                response = searchRequestBuilder.execute().actionGet();
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getGroupByAssetInfoAndCountApiTagEsTimer().record(String.valueOf(elasticSearchRequest.getGroupByList()), processingTime);
                Instant finishESTime = Instant.now();
                long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                log.info("ES countQueryWithSubAggsOpenPorts took: " + timeElapsed + "ms.");
                log.debug("ES query returned response : {}", response);
            } catch (Exception e) {
                log.error("Es execution failed in method countQueryWithSubAggsOpenPorts for query : [{}] and exception is  ",searchRequestBuilder, e);
                monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }

            result.setTotalCount(response.getHits().getTotalHits());
            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                log.info("ES query returned successfully. Reading aggregation results.");
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);

                if (!elasticSearchRequest.isNeedNestedTotalCount() || !(aggregation instanceof InternalNested)) {
                    Terms outerTermsAgg = null;

                    Filter filterAgg = (Filter) aggregation;
                    outerTermsAgg = filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                    readBiFieldAggregations(elasticSearchRequest, outerTermsAgg, innerAggType, result);
                } else {
                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;
                        result.setTotalCount(nestedAggr.getDocCount());
                        // Get the sub-aggregation
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();
                        Terms outerTermsAgg = null;
                        Filter filterAgg = (Filter) internalAggregations.get(ElasticConstants.ITAM_FILTERED_AGGREGATION_NAME);
                        outerTermsAgg = (Terms) filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                        readBiFieldAggregations(elasticSearchRequest, outerTermsAgg, innerAggType, result);

                    }
                }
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

    /**
     * Note : 1. Currently supports terms aggregations for first group by field and terms or cardinality aggregation for the
     *        second group-by field.
     * Note : 2. Nested type is checked only for the first group-by field. If first one is a sub-field of a nested type and nested counts are
     *        required, second field is assumed to be another field of the same nested type.
     *
     * @param filterQuery Filter to be applied in aggregation.
     * @param groupByList An Ordered list of aggregation fields. Currently, two are a must.
     * @param needNestedAgg Boolean indicating if nested aggregation is to be built if the first
     *                      group-by field is of nested type. See notes.
     * @param limit No. of buckets to be returned in terms aggregations.
     * @param outerAggType
     * @param innerAggType
     * @param sortField
     * @param interval
     * @return
     * @throws Exception
     */
    private List<AbstractAggregationBuilder> prepareBiFieldSubAggregationsOpenPorts(IndexSearchKey mappingIndex, String filterQuery, List<String> groupByList, boolean needNestedAgg, Number limit, String outerAggType, String innerAggType, String sortField, String interval) throws Exception {
        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        LinkedHashMap<String, String> sortMap = null;
        if (sortField != null) {
            sortMap = elasticSearchUtil.convertMultiJsonToMap(sortField);
        }

        String outerGrpByField = groupByList.get(0);
        String innerGrpByField = groupByList.get(1);

        int performOuterSort = 0;

        if (sortMap.containsKey(outerGrpByField)) {
            performOuterSort = 1;
        }

        log.info("Building aggregations for : outer - [{}] and inner - [{}]", outerGrpByField, innerGrpByField);

        // NOTE : Checking only for outer field.
        //Field outerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex, groupByList.get(0));
        Field outerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex, groupByList.get(0));
        if (outerGroupByTokenField == null) {
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "Group-by token [" + groupByList.get(0) + "] does not exist in ES index.");
        }
        boolean isNested = outerGroupByTokenField.isNested();

       // Field innerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex, groupByList.get(1));
        Field innerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex,
                groupByList.get(1));
        if (innerGroupByTokenField == null) {
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION,
                    "Group-by token [" + groupByList.get(1) + "] does not exist in ES index.");
        }


        //Determine if the current group by token has a keyword sub field
        outerGrpByField = transformForKeyword(groupByList.get(0), outerGroupByTokenField, mappingIndex);

        //Determine if the current group by token has a keyword sub field
        innerGrpByField = transformForKeyword(groupByList.get(1), innerGroupByTokenField, mappingIndex);

        // build filter
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            QqlInterpreter qqlInterpreter = getQQLInterpreter();
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery,esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx())).factory().call();
        }

        if (isNested && needNestedAgg) {
            log.debug("Building nested aggregation.");
            String nestedPath = outerGroupByTokenField.nestPath();

            NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);

            // TODO : Revisit this for nested path being sent as second param.
            List<QueryBuilder> grpByFilters = getNestedTypeQueryBuilders(queryBuilders, nestedPath);
            QueryBuilder aggFilter = buildGrpByFilter(grpByFilters);
            if (aggFilter == null) {
                aggFilter = QueryBuilders.matchAllQuery();
            }
            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter(ElasticConstants.ITAM_FILTERED_AGGREGATION_NAME, aggFilter);
            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0))
                    .field(outerGrpByField);

            outerTermsAggBuilder.size(ElasticConstants.TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);
            if (performOuterSort == 1) {
                addTermSort(sortMap, outerTermsAggBuilder, groupByList.get(0));
            }
            if (GroupByType.forType(innerAggType).equals(GroupByType.COUNT)) {
                TermsAggregationBuilder innerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(1))
                        .field(innerGrpByField);
                innerTermsAggBuilder.size(ElasticConstants.TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);
                outerTermsAggBuilder.subAggregation(innerTermsAggBuilder);
            } else if (GroupByType.forType(innerAggType).equals(GroupByType.DISTINCT)) {
                CardinalityAggregationBuilder cardinality = getCardinalityAggregationBuilder(groupByList.get(1), innerGrpByField);
                outerTermsAggBuilder.subAggregation(cardinality);
            }
            filterAgg.subAggregation(outerTermsAggBuilder);
            nestedAggrBuilder.subAggregation(filterAgg);
            aggregationBuilderList.add(nestedAggrBuilder);
        } else {
            /*AggregationBuilder filter = null;
            if (!StringUtils.isEmpty(filterAttr)) {
                filter = AggregationBuilders.filter("filterQ", QueryBuilders.termQuery(filterAttr,filterVal));
            }*/
            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter("outer", queryBuilders.get(0));

            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0))
                    .field(outerGrpByField);
            outerTermsAggBuilder.size(ElasticConstants.TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);
            if (performOuterSort == 1) {
                addTermSort(sortMap, outerTermsAggBuilder, groupByList.get(0));
            }
            if (GroupByType.forType(innerAggType).equals(GroupByType.COUNT)) {
                TermsAggregationBuilder innerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(1))
                        .field(innerGrpByField);
                innerTermsAggBuilder.size(ElasticConstants.TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE);
                outerTermsAggBuilder.subAggregation(innerTermsAggBuilder);
            } else if (GroupByType.forType(innerAggType).equals(GroupByType.DISTINCT)) {
                CardinalityAggregationBuilder cardinality = getCardinalityAggregationBuilder(groupByList.get(1), innerGrpByField);
                outerTermsAggBuilder.subAggregation(cardinality);
            }

            filterAgg.subAggregation(outerTermsAggBuilder);
            aggregationBuilderList.add(filterAgg);
        }
        return aggregationBuilderList;
    }

    private List<QueryBuilder> getNestedTypeQueryBuilders(List<QueryBuilder> builders, String nestedType) {
        List<QueryBuilder> filterQueriesForGroupBy = new ArrayList<QueryBuilder>();
        if (builders != null) {
            QueryBuilder qb = builders.get(0);
            if (qb instanceof BoolQueryBuilder) {
                List<QueryBuilder> boolQBList = ((BoolQueryBuilder) qb).should();
                // Iterate through boolQBList
                for (QueryBuilder bqb : boolQBList) {
                    if (bqb instanceof NestedQueryBuilder) {
                        NestedQueryBuilder nqb = (NestedQueryBuilder) bqb;
                        if (nqb.query().toString().contains(nestedType + ".")) {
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
        return filterQueriesForGroupBy;
    }

    public List<NestedQueryBuilder> parseBoolQBForSoftwareNestedQB(QueryBuilder bqb, List<NestedQueryBuilder> resNQBList) {
        List<QueryBuilder> boolQBList = ((BoolQueryBuilder) bqb).should();
        for (QueryBuilder currBqb : boolQBList) {
            if (currBqb instanceof NestedQueryBuilder) {
                NestedQueryBuilder currNqb = (NestedQueryBuilder) currBqb;
                if (currNqb.query().toString().contains("software.")) {
                    resNQBList.add(currNqb);
                }
            } else if (currBqb instanceof BoolQueryBuilder) {
                parseBoolQBForSoftwareNestedQB(currBqb, resNQBList);
            }
        }
        return resNQBList;
    }

    private QueryBuilder buildGrpByFilter(List<QueryBuilder> filterQueriesForGroupBy) {
        QueryBuilder filterQb = null;
        if (!filterQueriesForGroupBy.isEmpty()) {
            int filterQueriesForGroupBySize = filterQueriesForGroupBy.size();
            if (filterQueriesForGroupBySize == 1) {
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
                    minShouldMatches = (filterQueriesForGroupBySize % 2 == 0) ? (filterQueriesForGroupBySize / 2) + 1 : (filterQueriesForGroupBySize + 1) / 2;
                }
                boolFilterQB.minimumShouldMatch(minShouldMatches);
                filterQb = boolFilterQB;
            }

        } else {
            return QueryBuilders.matchAllQuery();
        }
        return filterQb;
    }

    private String transformForKeyword(String groupByToken, Field groupByTokenField, IndexSearchKey indexName) {

        // By default, return the same token
        String transformedToken = groupByToken;
        String tokenFieldType = groupByTokenField.type();
        if (ElasticConstants.TEXT_STR.equalsIgnoreCase(tokenFieldType)) {
           // Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getType(indexName).fields().get(groupByTokenField.fullName() + ".keyword");
            Field currGroupByTokenKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(indexName, groupByTokenField.fullName() + ".keyword");
            if (currGroupByTokenKeywordField != null) {
                String keywordFieldType = currGroupByTokenKeywordField.type();
                if (ElasticConstants.KEYWORD_STRING.equalsIgnoreCase(keywordFieldType)) {
                    transformedToken = groupByToken + ".keyword";
                }
            }
        }
        return transformedToken;

    }

    public ElasticBiFieldGroupByResult countQueryWithSubAggs(String customerUUID,ElasticSearchRequest elasticSearchRequest, String filter, String outerAggType, String innerAggType, String type, IndexSearchKey mappingIndex, String... indices) throws ITAMElasticSearchException {
        ElasticBiFieldGroupByResult result = new ElasticBiFieldGroupByResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }

           // IndexKey mappingIndex = IndexKey.of(esConfig.getEsIndexName(), esConfig.getEsIndexDocumentType(), Optional.absent());

            if (elasticSearchRequest.getFilter() != null) {

                SearchQuery searchQuery = SearchQuery.builder().qqlQuery(elasticSearchRequest.getFilter()).build();

                SearchQueryService service = esFactory.getSearchQueryService();

                QueryBuilder builder = service.retrieveSearchBuilder(searchQuery, esConfig.getEsPSAssetDocumentType(), esConfig.getIndexKeyMap(), queryProvider.getFilterComposerForTagExpansion(customerUUID), null);

                if(builder != null){
                    searchRequestBuilder.setQuery(builder);
                }


                /*QqlInterpreter qqlInterpreter = getQQLInterpreter();
                List<QueryBuilder> builders = (List) ((ParsedQuery) qqlInterpreter.parse(elasticSearchRequest.getFilter(), ImmutableMap.of("platform.entityClass", mappingIndex))).factory().call();
                if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);*/
            }

            List<AbstractAggregationBuilder> aggregationBuilderList = prepareBiFieldSubAggregations(mappingIndex, elasticSearchRequest.getFilter(), elasticSearchRequest.getGroupByList(),
                    elasticSearchRequest.isNeedNestedTotalCount(), elasticSearchRequest.getLimit(), outerAggType, innerAggType, elasticSearchRequest.getSort(), elasticSearchRequest.getInterval());

            aggregationBuilderList.forEach(searchRequestBuilder::addAggregation);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);

            //log.info("Firing query : {} " + searchRequestBuilder);
            SearchResponse response = null;
            try {
                Instant startESTime = Instant.now();
                long processingStartTime = System.nanoTime();
                response = searchRequestBuilder.execute().actionGet();
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getGroupByAssetInfoAndCountApiTagEsTimer().record(String.valueOf(elasticSearchRequest.getGroupByList()), processingTime);
                Instant finishESTime = Instant.now();
                long timeElapsed = Duration.between(startESTime, finishESTime).toMillis();
                log.info("ES countQueryWithSubAggs took: " + timeElapsed + "ms for query: " + searchRequestBuilder);
                log.debug("ES query returned response : {}", response);
            } catch (Exception e) {
                log.error("Es execution failed in method countQueryWithSubAggs for query : [{}] and exception is  ",searchRequestBuilder, e);
                monitoringConfig.getEsExceptionTagCounter().increment(String.valueOf(elasticSearchRequest.getGroupByList()));
                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }

            result.setTotalCount(response.getHits().getTotalHits());
            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                log.info("ES query returned successfully. Reading aggregation results.");
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);

                if (!elasticSearchRequest.isNeedNestedTotalCount() || !(aggregation instanceof InternalNested)) {
                    Terms outerTermsAgg = null;

                    Filter filterAgg = (Filter) aggregation;
                    outerTermsAgg = filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                    readBiFieldAggregations(elasticSearchRequest, outerTermsAgg, innerAggType, result);
                } else {
                    if (aggregation instanceof InternalNested) {
                        Nested nestedAggr = (Nested) aggregation;
                        result.setTotalCount(nestedAggr.getDocCount());
                        // Get the sub-aggregation
                        InternalAggregations internalAggregations = (InternalAggregations) nestedAggr.getAggregations();
                        Terms outerTermsAgg = null;
                        Filter filterAgg = (Filter) internalAggregations.get(ElasticConstants.ITAM_FILTERED_AGGREGATION_NAME);
                        outerTermsAgg = (Terms) filterAgg.getAggregations().get(elasticSearchRequest.getGroupByList().get(0));
                        readBiFieldAggregations(elasticSearchRequest, outerTermsAgg, innerAggType, result);

                    }
                }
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

    /**
     * Note : 1. Currently supports terms aggregations for first group by field and terms or cardinality aggregation for the
     *        second group-by field.
     * Note : 2. Nested type is checked only for the first group-by field. If first one is a sub-field of a nested type and nested counts are
     *        required, second field is assumed to be another field of the same nested type.
     *
     * @param filterQuery Filter to be applied in aggregation.
     * @param groupByList An Ordered list of aggregation fields. Currently, two are a must.
     * @param needNestedAgg Boolean indicating if nested aggregation is to be built if the first
     *                      group-by field is of nested type. See notes.
     * @param limit No. of buckets to be returned in terms aggregations.
     * @param outerAggType
     * @param innerAggType
     * @param sortField
     * @param interval
     * @return
     * @throws Exception
     */
    private List<AbstractAggregationBuilder> prepareBiFieldSubAggregations(IndexSearchKey mappingIndex, String filterQuery, List<String> groupByList, boolean needNestedAgg, Number limit, String outerAggType, String innerAggType, String sortField, String interval) throws Exception {
        List<AbstractAggregationBuilder> aggregationBuilderList = new ArrayList<>(1);

        String outerGrpByField = groupByList.get(0);
        String innerGrpByField = groupByList.get(1);

        log.info("Building aggregations for : outer - [{}] and inner - [{}]", outerGrpByField, innerGrpByField);

        //String indexName = esConfig.getEsIndexName(); // TODO : Parameterize
        // NOTE : Checking only for outer field.
        Field outerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex, groupByList.get(0));
        log.info("Index name is [{}] and group by field is [{}] and current group by string field is [{}]",mappingIndex,groupByList.get(0), outerGroupByTokenField);
        if (outerGroupByTokenField == null) {
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "Group-by token [" + groupByList.get(0) + "] does not exist in ES index.");
        }
        boolean isNested = outerGroupByTokenField.isNested();

        Field innerGroupByTokenField = elasticSearchFactory.getSchemaMetaDataManager().getField(mappingIndex,
                groupByList.get(1));
        if (innerGroupByTokenField == null) {
            throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION,
                    "Group-by token [" + groupByList.get(1) + "] does not exist in ES index.");
        }


        //Determine if the current group by token has a keyword sub field
        outerGrpByField = transformForKeyword(groupByList.get(0), outerGroupByTokenField, mappingIndex);

        //Determine if the current group by token has a keyword sub field
        innerGrpByField = transformForKeyword(groupByList.get(1), innerGroupByTokenField, mappingIndex);

        // build filter
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        if (StringUtils.isEmpty(filterQuery)) {
            log.debug("No filter provided. Building 'match_all' query.");
            queryBuilders.add(QueryBuilders.matchAllQuery());
        } else {
            QqlInterpreter qqlInterpreter = getQQLInterpreter();
            queryBuilders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx())).factory().call();
        }

        if (isNested && needNestedAgg) {
            log.debug("Building nested aggregation.");
            String nestedPath = outerGroupByTokenField.nestPath();

            NestedAggregationBuilder nestedAggrBuilder = AggregationBuilders.nested("aggs", nestedPath);

            // TODO : Revisit this for nested path being sent as second param.
            List<QueryBuilder> grpByFilters = getNestedTypeQueryBuilders(queryBuilders, nestedPath);
            QueryBuilder aggFilter = buildGrpByFilter(grpByFilters);
            if (aggFilter == null) {
                aggFilter = QueryBuilders.matchAllQuery();
            }
            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter(ElasticConstants.ITAM_FILTERED_AGGREGATION_NAME, aggFilter);
            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0))
                    .field(outerGrpByField);

            outerTermsAggBuilder.size(esConfig.getDefaultTermsMaxSize());
            if (GroupByType.forType(innerAggType).equals(GroupByType.COUNT)) {
                TermsAggregationBuilder innerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(1))
                        .field(innerGrpByField);
                innerTermsAggBuilder.size(esConfig.getDefaultTermsMaxSize());
                outerTermsAggBuilder.subAggregation(innerTermsAggBuilder);
            } else if (GroupByType.forType(innerAggType).equals(GroupByType.DISTINCT)) {
                CardinalityAggregationBuilder cardinality = getCardinalityAggregationBuilder(groupByList.get(1), innerGrpByField);
                outerTermsAggBuilder.subAggregation(cardinality);
            }
            filterAgg.subAggregation(outerTermsAggBuilder);
            nestedAggrBuilder.subAggregation(filterAgg);
            aggregationBuilderList.add(nestedAggrBuilder);
        } else {
            /*AggregationBuilder filter = null;
            if (!StringUtils.isEmpty(filterAttr)) {
                filter = AggregationBuilders.filter("filterQ", QueryBuilders.termQuery(filterAttr,filterVal));
            }*/
            AbstractAggregationBuilder filterAgg = AggregationBuilders.filter("outer", queryBuilders.get(0));

            TermsAggregationBuilder outerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(0))
                    .field(outerGrpByField);
            outerTermsAggBuilder.size(esConfig.getDefaultTermsMaxSize());
            if (GroupByType.forType(innerAggType).equals(GroupByType.COUNT)) {
                TermsAggregationBuilder innerTermsAggBuilder = AggregationBuilders.terms(groupByList.get(1))
                        .field(innerGrpByField);
                innerTermsAggBuilder.size(esConfig.getDefaultTermsMaxSize());
                outerTermsAggBuilder.subAggregation(innerTermsAggBuilder);
            } else if (GroupByType.forType(innerAggType).equals(GroupByType.DISTINCT)) {
                CardinalityAggregationBuilder cardinality = getCardinalityAggregationBuilder(groupByList.get(1), innerGrpByField);
                outerTermsAggBuilder.subAggregation(cardinality);
            }

            filterAgg.subAggregation(outerTermsAggBuilder);
            aggregationBuilderList.add(filterAgg);
        }
        return aggregationBuilderList;

    }

    public ElasticResult getAssetDetailsForTrafficSummary(String customerUUID, ElasticSearchRequest elasticSearchRequest,String type, String staticIndex, String... indices){

        ElasticResult elasticResult = new ElasticResult();
        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }

            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(esConfig.getEsIndexDocumentType());

            SearchQuery searchQuery = SearchQuery.builder().qqlQuery(elasticSearchRequest.getFilter()).offset((0 * 10)).limit(10).build();
            List<QueryBuilder> builders;
            try {


                //builders = (List)((ParsedQuery)qqlInterpreter.parse(filterQuery)).factory().call();
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                SearchQueryService service = esFactory.getSearchQueryService();
                // builders = (List) ((ParsedQuery) qqlInterpreter.parse(filterQuery, ImmutableMap.of("platform.entityClass", staticIndex))).factory().call();
                QueryBuilder builder1 = service.retrieveSearchBuilder(searchQuery, esConfig.getEsPSAssetDocumentType(), esConfig.getIndexKeyMap(), null, null);

                searchRequestBuilder.setQuery(builder1);

                /*if (builders != null)
                    builders.forEach(searchRequestBuilder::setQuery);*/
            } catch (Exception e) {
                throw new ITAMElasticSearchException(QQLValidationError.QQL_INVALID_FILTER_EXCEPTION, e.getMessage(), e);
            }

            log.info("Firing query : " + searchRequestBuilder);
            SearchResponse searchResponse;

            long esProcessingStartTime = System.nanoTime();

            try {
                searchResponse = searchRequestBuilder.execute().actionGet();
                long esProcessingTime = System.nanoTime() - esProcessingStartTime;
                monitoringConfig.getAssetDetailsApiEsTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
                log.debug("ES query returned response : {}", searchResponse); // TODO : check readable?
            } catch (Exception e) {
                log.error("Es execution failed in method getAssetDetailsForTrafficSummary for query : [{}] and exception is  ",searchRequestBuilder, e);
                monitoringConfig.getEsExceptionCounter().increment();
                throw new ITAMElasticSearchException(ElasticSearchErrorCode.ELASTIC_READ_EXCEPTION, "ElasticSearch Query execution failed due to:" + e.getMessage(), e);
            }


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

        }catch (Exception e){
            log.error("error occurred while getting result from ES", e);
        }

        return elasticResult;

    }

}
