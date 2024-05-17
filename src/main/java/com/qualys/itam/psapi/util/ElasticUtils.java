package com.qualys.itam.psapi.util;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.elasticsearch.QueryQqlFactory;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.schema.Field;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.SearchTokenMapping;
import com.qualys.itam.psapi.elasticsearch.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.qql.QqlInterpreter;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.ElasticsearchException;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;

import static com.qualys.itam.psapi.config.ElasticSearchConfig.TRAFFIC_ES_TYPE;

@Service
@Slf4j
public class ElasticUtils {


    @Autowired
    ElasticSearchConfig esConfig;

    @Autowired
    private QueryQqlFactory queryQqlFactory;

    @Autowired
    private SearchTokenMapping searchTokenMappingConfig;

    @Autowired
    private PSCustomerIndexProvider psCustomerIndexProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    ElasticSearchFactory elasticSearchFactory;

    public boolean isValidQQLFilter(String filter) throws ElasticsearchException {
        try {
            if (StringUtils.isEmpty(filter))
                return false;

            QqlInterpreter qqlInterpreter = getQQLInterpreter();
            String tempFilter = filter;
            tempFilter = replaceUserTokens(tempFilter);
            qqlInterpreter.parse(tempFilter, esConfig.qqlParserContext(TRAFFIC_ES_TYPE).getCtx());
            return true;
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid filter:" + e.getMessage(), e);
        }
    }

    public String replaceUserTokens(String query) {
        String updatedQuery = query;

        for (Map.Entry<String, String> searchTokenMapping : searchTokenMappingConfig.getSearchTokens().entrySet()) {
            updatedQuery = updatedQuery.replaceAll(searchTokenMapping.getKey() + "\\s*:(?!\\s*\\()", searchTokenMapping.getValue() + ":")
                    .replaceAll(searchTokenMapping.getKey() + " \\s*(?i)is null\\s*", searchTokenMapping.getValue() + " is null ")
                    .replaceAll(searchTokenMapping.getKey() + "\\s*[<(!=)]\\s*", searchTokenMapping.getValue() + " < ")
                    .replaceAll(searchTokenMapping.getKey() + "\\s*[>(!=)]\\s*", searchTokenMapping.getValue() + " > ");
        }

        return updatedQuery;
    }
    public LinkedHashMap<String, String> convertMultiJsonToMap(String jsonString) throws ElasticsearchException {

        try {
            LinkedHashMap<String, String> sortMap = new LinkedHashMap<>();
            LinkedList<Map> list = objectMapper.readValue(jsonString, LinkedList.class);
            if (list != null) {
                for (Map sortMapTemp : list) {
                    Iterator<Map.Entry> entryIterator = sortMapTemp.entrySet().iterator();
                    while (entryIterator.hasNext()) {
                        Map.Entry entry = entryIterator.next();
                        String key = entry.getKey().toString();
                        Object value = entry.getValue();
                        if (value instanceof String) {
                            sortMap.put(key, (String) value);
                        } else {
                            throw new Exception("This is an array of comma separated key:value JSON");
                        }
                    }
                }
            }
            return sortMap;
        } catch (JsonMappingException e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid Json " + jsonString + " This is an array of comma separated key:value JSON");
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid Json " + jsonString + " " + e.getMessage());
        }
    }


    public void setSortParamInEsBuilder(SearchRequestBuilder searchRequestBuilder, LinkedHashMap<String, String> sortParamMap) {

        Iterator<String> iterator = sortParamMap.keySet().iterator();
        while (iterator.hasNext()) {
            String key = iterator.next();
            if (Constants.ASC.equalsIgnoreCase(sortParamMap.get(key)))
                searchRequestBuilder.addSort(prePareSortField(key), SortOrder.ASC);
            else if (Constants.DESC.equalsIgnoreCase(sortParamMap.get(key)))
                searchRequestBuilder.addSort(prePareSortField(key), SortOrder.DESC);
            else
                throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.QQL_INVALID_SORT_PARAM_EXCEPTION, String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
        }

    }

    /**
     * Given a an attribute, appends .keyword if required.
     * TODO : Reuse for group by.
     *
     * @param sortField
     * @return
     */
    protected String prePareSortField(String sortField) {
        IndexSearchKey key = esConfig.getIndexKeyFromType(TRAFFIC_ES_TYPE);
        Field esSortField = elasticSearchFactory.getSchemaMetaDataManager().getField(key, sortField);
        String esSortFieldType = esSortField.type();

        if (Constants.TEXT_STR.equalsIgnoreCase(esSortFieldType)) {
            Field esSortFieldKeywordField = elasticSearchFactory.getSchemaMetaDataManager().getField(key, esSortField.fullName() + ".keyword");
            if (esSortFieldKeywordField != null) {
                if (Constants.KEYWORD_STRING.equalsIgnoreCase(esSortFieldKeywordField.type())) {
                    return sortField + ".keyword";
                }
            }

        }

        return sortField;
    }


    protected QqlInterpreter getQQLInterpreter() {
        return new QqlInterpreter(queryQqlFactory);
    }
}
