package com.qualys.itam.psapi.elasticsearch.service;

import com.google.common.collect.ImmutableMap;
import com.qualys.elasticsearch.ParsedQuery;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.response.ElasticInnerHitsResult;
import com.qualys.itam.psapi.elasticsearch.util.ElasticSearchUtil;
import com.qualys.qql.QqlInterpreter;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.common.document.DocumentField;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.InnerHitBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHitField;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.fetch.subphase.FetchSourceContext;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;


/**
 * Use this service to query on nested documents.
 */
@Service
public class ElasticInnerHitsService extends AbstractElasticService {

    private static final String ASC = "asc";
    private static final String DESC = "desc";

    @Autowired
    private ElasticSearchUtil elasticSearchUtil;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    /**
     * Inner Hit Query
     * <p>
     * This method will filter nested documents using filterQueryList and nesting level
     * For Ex : Give me all the instances with certificate with port 443
     * ********************************************************************************************
     * Example Document hierarchy
     * <p>
     * Asset                                                                            LEVEL 0 (Parent)
     * Certificate 1                                                                 LEVEL 1
     * Instance 1                                                                 LEVEL 2
     * Instance 2                                                                 LEVEL 2
     * Certificate 2                                                                 LEVEL 1
     * Instance 1                                                                 LEVEL 2
     * Instance 2                                                                 LEVEL 2
     * *******************************************************************************************
     * <p>
     * 1) filterQueryList - This contains filter for every level
     * Ex : filterQueryList = [asset.name:xyz,asset.certificate.name:xyz AND asset.certificate.keySize:1024] So here at index 0 we have filter for top level and would be applied at asset level and index 1 will be applied at certificate level
     * <p>
     * 2) nestingLevel - This will have the level till which the filter needs to be applied
     * Ex : If you want to apply filter till instance level ,nestingLevel should be certificate.instance (For above sample hierarchy)
     * <p>
     * 3) sortParam - You can use this to Sort parent and nested document
     * Ex : [{"certificate.subject.name.raw":"asc"},{"certificate.instance.port":"desc"}] can be applied if you want to sort the certificates within asset based on certificate.subject.name and sort instances within certificates based on certificate.instance.port
     * NOTE : Inner Hits will be sorted within immediate parent only. So for above sample hierarchy instances will be sorted within certificate 1 or certificate 2 and not all 4 will be sorted within asset.
     * <p>
     * 4) sourceFetchFlag - Using this you can turn off the return of parent document to reduce network traffic.
     * <p>
     * 5) innerHitSize - Number of innerHits to return ,maximum could return 10000 Inner Hits per parent document.
     *
     * @param filterQueryList Filter list in order of nesting level
     * @param nestingLevel    Nesting level
     * @param sortParam       Sort Parameter JSON
     * @param type            Index Type
     * @param indices         Index names
     * @return List<ElasticInnerHitsResult> source and innerHits
     * @throws ITAMElasticSearchException
     */

    public List<ElasticInnerHitsResult> executeInnerHitsQuery(List<String> filterQueryList, String nestingLevel, String sortParam, int pageNumber, int pageSize, String type, List<String> docValues, IndexSearchKey mappingIndex, String... indices) throws ITAMElasticSearchException {
        return executeInnerHitsQuery(filterQueryList, nestingLevel, sortParam, false, pageNumber, pageSize, pageSize, type, docValues, mappingIndex, indices);
    }

    /**
     * Inner Hit Query
     * <p>
     * This method will filter nested documents using filterQueryList and nesting level
     * For Ex : Give me all the instances with certificate with port 443
     * ********************************************************************************************
     * Example Document hierarchy
     * <p>
     * Asset                                                                            LEVEL 0 (Parent)
     * Certificate 1                                                                 LEVEL 1
     * Instance 1                                                                 LEVEL 2
     * Instance 2                                                                 LEVEL 2
     * Certificate 2                                                                 LEVEL 1
     * Instance 1                                                                 LEVEL 2
     * Instance 2                                                                 LEVEL 2
     * *******************************************************************************************
     * <p>
     * 1) filterQueryList - This contains filter for every level
     * Ex : filterQueryList = [asset.name:xyz,asset.certificate.name:xyz AND asset.certificate.keySize:1024] So here at index 0 we have filter for top level and would be applied at asset level and index 1 will be applied at certificate level
     * <p>
     * 2) nestingLevel - This will have the level till which the filter needs to be applied
     * Ex : If you want to apply filter till instance level ,nestingLevel should be certificate.instance (For above sample hierarchy)
     * <p>
     * 3) sortParam - You can use this to Sort parent and nested document
     * Ex : [{"certificate.subject.name.raw":"asc"},{"certificate.instance.port":"desc"}] can be applied if you want to sort the certificates within asset based on certificate.subject.name and sort instances within certificates based on certificate.instance.port
     * NOTE : Inner Hits will be sorted within immediate parent only. So for above sample hierarchy instances will be sorted within certificate 1 or certificate 2 and not all 4 will be sorted within asset.
     * <p>
     * 4) sourceFetchFlag - Using this you can turn off the return of parent document to reduce network traffic.
     * <p>
     * 5) innerHitSize - Number of innerHits to return ,maximum could return 10000 Inner Hits per parent document.
     *
     * @param filterQueryList Filter list in order of nesting level
     * @param nestingLevel    Nesting level
     * @param sortParam       Sort Parameter JSON
     * @param sourceFetchFlag Fetch source
     * @param pageNumber      Page number
     * @param pageSize        Page size
     * @param innerHitSize    Inner hit size
     * @param type            Index Type
     * @param indices         Index names
     * @return List<ElasticInnerHitsResult> source and innerHits
     * @throws ITAMElasticSearchException
     */

    private List<ElasticInnerHitsResult> executeInnerHitsQuery(List<String> filterQueryList, String nestingLevel, String sortParam, boolean sourceFetchFlag, int pageNumber, int pageSize, int innerHitSize, String type, List<String> docValues, IndexSearchKey mappingIndex, String... indices) throws ITAMElasticSearchException {
        List<ElasticInnerHitsResult> elasticInnerHitsResultsList = null;
        try {
            if (StringUtils.isEmpty(nestingLevel))
                throw new ITAMElasticSearchException("ElasticInnerHits Query execution failed because nestingLevel is NULL or Empty ");

            SearchRequestBuilder searchRequestBuilder;
            try {
                Map<String, SortBuilder> sortBuilderMap = getSortBuilderMap(sortParam);


                String[] path = generatePathFromNestingLevel(nestingLevel);
                QqlInterpreter qqlInterpreter = getQQLInterpreter();
                QueryBuilder innerHitQueryBuilder = generateBuilders(mappingIndex, filterQueryList, qqlInterpreter, 0, path, sortBuilderMap, pageNumber*pageSize, innerHitSize, docValues);

                searchRequestBuilder = client.prepareSearch(indices).setIndicesOptions(IndicesOptions.fromOptions(true, true, true, true));
                searchRequestBuilder.setFetchSource(sourceFetchFlag);
                searchRequestBuilder.setFrom(0);
                searchRequestBuilder.setSize(pageSize);
                searchRequestBuilder.setQuery(innerHitQueryBuilder);

                if (type != null)
                    searchRequestBuilder.setTypes(type);

//                System.out.println(" searchRequestBuilder : " + searchRequestBuilder);
            } catch (Exception e) {
                throw new ITAMElasticSearchException("ElasticInnerHits Query execution failed : Unable to generate Builders ", e);
            }
            long esProcessingStartTime = System.nanoTime();
            SearchResponse searchResponse = searchRequestBuilder.execute().actionGet();
            long esProcessingTime = System.nanoTime() - esProcessingStartTime;
            monitoringConfig.getInnerHitEsTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
            SearchHits searchHits = searchResponse.getHits();
            if (searchHits != null) {
                SearchHit[] searchHitArray = searchHits.getHits();
                if (searchHitArray != null)
                    elasticInnerHitsResultsList = generateInnerResponse(searchHitArray);
            }
        } catch (ITAMElasticSearchException e) {
            throw e;
        } catch (Exception e) {
            throw new ITAMElasticSearchException("ElasticInnerHits Query execution failed due to unknown reason ", e);
        }
        return elasticInnerHitsResultsList != null ? elasticInnerHitsResultsList : Collections.emptyList();
    }

    private List<ElasticInnerHitsResult> generateInnerResponse(SearchHit[] searchHitArray) {
        List<ElasticInnerHitsResult> elasticInnerHitsResultList = new ArrayList<>();
        for (SearchHit searchHit : searchHitArray) {
            ElasticInnerHitsResult elasticInnerHitsResult = new ElasticInnerHitsResult();
            elasticInnerHitsResult.setSource(searchHit.getSourceAsMap());
            // TODO : Remove hard-coding and Changed Filed name to Doc type for removing compilation
            if (searchHit.field("software.id") != null) {
                SearchHitField searchHitField = searchHit.field("software.id");
                elasticInnerHitsResult.setId(searchHitField.getValue());
//                System.out.println("searchHitField.getValue() : " + searchHitField.getValue());
            }

//            System.out.println("searchHit.getField(\"software.id\") : " + searchHit.getField("software.id"));
            if (searchHit.getInnerHits() != null) {
                for (Map.Entry<String, SearchHits> searchHitFields : searchHit.getInnerHits().entrySet()) {
                    SearchHit[] searchHitArrayInner = searchHitFields.getValue().getHits();
                    long totalHits = searchHitFields.getValue().getTotalHits();
                    elasticInnerHitsResult.setTotalHits(totalHits);
                    List<ElasticInnerHitsResult> elasticInnerHitsResultList1 = generateInnerResponse(searchHitArrayInner);
                    elasticInnerHitsResult.setInnerHits(elasticInnerHitsResultList1);
                }
            } else {
                elasticInnerHitsResult.setTotalHits(0);
                elasticInnerHitsResult.setInnerHits(Collections.emptyList());
            }
            elasticInnerHitsResultList.add(elasticInnerHitsResult);
        }
        return elasticInnerHitsResultList;
    }

    private String[] generatePathFromNestingLevel(String nestingLevel) {
        String temp[] = nestingLevel.split("\\.");
        String[] path = new String[temp.length];
        path[0] = temp[0];
        for (int i = 1; i < temp.length; i++) {
            path[i] = path[i - 1] + "." + temp[i];
        }
        return path;
    }

    private QueryBuilder generateBuilders(IndexSearchKey indexName, List<String> filterQueryList, QqlInterpreter queryInterpreter, int level, String[] path, Map<String, SortBuilder> sortBuilders, int offset, int innerHitSize, List<String> docValues) {
        try {
            if (level == 0) {
                if (filterQueryList == null || filterQueryList.size() < level || StringUtils.isEmpty(filterQueryList.get(level)))
                    return QueryBuilders.boolQuery().should(QueryBuilders.matchAllQuery()).should(generateBuilders(indexName, filterQueryList, queryInterpreter, ++level, path, sortBuilders, offset, innerHitSize, docValues)).minimumShouldMatch("2");
                else {
                    BoolQueryBuilder builder = getBuilderFromQQL(indexName, queryInterpreter, filterQueryList, level);
                    int minimum_match = Integer.parseInt(builder.minimumShouldMatch() != null ? builder.minimumShouldMatch() : "1");
                    return builder.should(generateBuilders(indexName, filterQueryList, queryInterpreter, ++level, path, sortBuilders, offset, innerHitSize, docValues)).minimumShouldMatch(String.valueOf(++minimum_match));
                }
            } else if (level == path.length) {
                if (filterQueryList == null || filterQueryList.size() < level || StringUtils.isEmpty(filterQueryList.get(level))) {
                    return QueryBuilders.nestedQuery(path[level - 1], QueryBuilders.boolQuery().should(QueryBuilders.matchAllQuery()), ScoreMode.Avg).innerHit(getInnerHitBuilder(sortBuilders, path, level - 1, offset, innerHitSize, docValues));
                } else {
                    BoolQueryBuilder builder = getBuilderFromQQL(indexName, queryInterpreter, filterQueryList, level);
                    return QueryBuilders.nestedQuery(path[level - 1], builder, ScoreMode.Avg).innerHit(getInnerHitBuilder(sortBuilders, path, level - 1, offset, innerHitSize, docValues));
                }
            } else {
                if (filterQueryList == null || filterQueryList.size() < level || StringUtils.isEmpty(filterQueryList.get(level)))
                    return QueryBuilders.nestedQuery(path[level - 1], QueryBuilders.boolQuery().should(QueryBuilders.matchAllQuery()).should(generateBuilders(indexName, filterQueryList, queryInterpreter, level + 1, path, sortBuilders, offset, innerHitSize, docValues)).minimumShouldMatch("2"), ScoreMode.Avg).innerHit(getInnerHitBuilder(sortBuilders, path, level - 1, offset, innerHitSize, docValues));
                else {
                    BoolQueryBuilder builder = getBuilderFromQQL(indexName, queryInterpreter, filterQueryList, level);
                    int minimum_match = Integer.parseInt(builder.minimumShouldMatch() != null ? builder.minimumShouldMatch() : "1");
                    return QueryBuilders.nestedQuery(path[level - 1], builder.should(generateBuilders(indexName, filterQueryList, queryInterpreter, level + 1, path, sortBuilders, offset, innerHitSize, docValues)).minimumShouldMatch(String.valueOf(++minimum_match)), ScoreMode.Avg).innerHit(getInnerHitBuilder(sortBuilders, path, level - 1, offset, innerHitSize, docValues));
                }
            }
        } catch (Exception e) {
            throw new ITAMElasticSearchException("ElasticInnerHits Query execution failed ,unable to generate builders " + e.getMessage(), e);
        }
    }

    private InnerHitBuilder getInnerHitBuilder(Map<String, SortBuilder> sortBuilderMap, String[] path, int level, int offset, int innerHitSize, List<String> docValues) {

        docValues = new ArrayList<>();
        InnerHitBuilder innerHitBuilder = null;
        FetchSourceContext fetchSourceContext = new FetchSourceContext(true);
        if (CollectionUtils.isEmpty(sortBuilderMap)) {
            innerHitBuilder = new InnerHitBuilder();
            if (!CollectionUtils.isEmpty(docValues)) {
                innerHitBuilder.setDocValueFields(docValues);
            }
            innerHitBuilder.setFetchSourceContext(fetchSourceContext);
            innerHitBuilder.setFrom(offset);
            return innerHitBuilder.setSize(innerHitSize);
        } else {
            Map<String, SortBuilder> tempSortMap = new HashMap<>(sortBuilderMap);
            final Set<Map.Entry<String, SortBuilder>> entrySet = tempSortMap.entrySet();
            for (int i = path.length - 1; i > level; i--) {
                final String pathValue = path[i];
                entrySet.removeIf(entry -> entry.getKey().startsWith(pathValue));
            }

            final Iterator<Map.Entry<String, SortBuilder>> iterator = entrySet.iterator();
            SortBuilder sortBuilder = null;
            while (iterator.hasNext()) {
                final Map.Entry<String, SortBuilder> entry = iterator.next();
                if (entry.getKey().startsWith(path[level])) {
                    sortBuilder = entry.getValue();
                    break;
                }
            }
            if (sortBuilder != null) {
                innerHitBuilder = new InnerHitBuilder();
                innerHitBuilder.setDocValueFields(docValues);
                innerHitBuilder.setFetchSourceContext(fetchSourceContext);
                innerHitBuilder.setFrom(offset);
                return innerHitBuilder.setSize(innerHitSize).addSort(sortBuilder);
            } else {
                innerHitBuilder = new InnerHitBuilder();
                innerHitBuilder.setDocValueFields(docValues);
                innerHitBuilder.setFetchSourceContext(fetchSourceContext);
                innerHitBuilder.setFrom(offset);
                return innerHitBuilder.setSize(innerHitSize);
            }
        }
    }

    private BoolQueryBuilder getBuilderFromQQL(IndexSearchKey mappingIndex, QqlInterpreter queryInterpreter, List<String> filterQueryList, int level) {
        try {
            List<BoolQueryBuilder> builders = (List) ((ParsedQuery) queryInterpreter.parse(filterQueryList.get(level), esConfig.qqlParserContext(esConfig.getEsPSAssetDocumentType()).getCtx())).factory().call();
            if (!(builders.get(0) instanceof BoolQueryBuilder)) {
                return QueryBuilders.boolQuery().should(builders.get(0));
            }
            return builders.get(0);
        } catch (Exception e) {
            throw new ITAMElasticSearchException("ElasticInnerHits : unable to generate builders from QQL " + e.getMessage(), e);
        }
    }

    private Map<String, SortBuilder> getSortBuilderMap(String sortParam) throws ITAMElasticSearchException {
        if (sortParam != null) {
            Map<String, SortBuilder> sortBuilderMap = new HashMap<>();
            //LinkedHashMap<String, String> sortParamMap = ElasticSearchUtil.convertMultiJsonToMap(sortParam);
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sortParam);
            Iterator<String> iterator = sortParamMap.keySet().iterator();

            while (iterator.hasNext()) {
                String key = iterator.next();
                SortBuilder sortBuilder;

                if (ASC.equalsIgnoreCase(sortParamMap.get(key))) {
                    sortBuilder = SortBuilders.fieldSort(key);
                    sortBuilder.order(SortOrder.ASC);
                } else if (DESC.equalsIgnoreCase(sortParamMap.get(key))) {
                    sortBuilder = SortBuilders.fieldSort(key);
                    sortBuilder.order(SortOrder.DESC);
                } else
                    throw new ITAMElasticSearchException(String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));

                sortBuilderMap.put(key, sortBuilder);
            }
            return sortBuilderMap;
        }
        return Collections.emptyMap();
    }
}
