package com.qualys.itam.psapi.elasticsearch.util;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.elasticsearch.client.Client;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Utility For Json operations Using Jackson library
 */
@Component
public class ElasticSearchUtil {


    private static final String type = "type";
    private static final String PROPERTIES = "properties";

    @Autowired
    private Client client;

    @Value("${elasticsearch.index.name}")
    private String esIndexName;

    @Autowired
    private ObjectMapper objectMapper;

    public String convertToJson(Object object) throws org.elasticsearch.ElasticsearchException {

        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid Json string " + e.getMessage());
        }
    }

    public LinkedHashMap convertToMap(String jsonString) throws org.elasticsearch.ElasticsearchException {

        try {
            return objectMapper.readValue(jsonString, LinkedHashMap.class);
        } catch (Exception e) {
            throw new org.elasticsearch.ElasticsearchException("Invalid Json string " + e.getMessage());
        }
    }

    public LinkedHashMap<String, String> convertMultiJsonToMap(String jsonString) throws org.elasticsearch.ElasticsearchException {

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

}
