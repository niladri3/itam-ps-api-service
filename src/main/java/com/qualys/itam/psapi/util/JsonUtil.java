package com.qualys.itam.psapi.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.introspect.Annotated;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.ser.FilterProvider;
import com.fasterxml.jackson.databind.ser.impl.SimpleBeanPropertyFilter;
import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;
import com.qualys.itam.psapi.code.ITAMConfigCommonErrorCode;
import com.qualys.itam.psapi.exception.ServiceException;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/**
 * Utility For Json operations Using Jackson library
 */
public class JsonUtil {

    private final static ObjectMapper objectMapper = new ObjectMapper().setAnnotationIntrospector(new FimFilteringIntrospector());

    public static String convertToJson(Object object) throws ServiceException {
        try {
            FilterProvider filter = new SimpleFilterProvider().addFilter(object.getClass().getName(), SimpleBeanPropertyFilter.serializeAllExcept()).setFailOnUnknownId(false);
            return objectMapper.writer(filter).writeValueAsString(object);
        } catch (Exception e) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_CONVERT_TO_JSON, e);
        }
    }

    public static LinkedHashMap convertToMap(String jsonString) throws ServiceException {
        try {
            return objectMapper.readValue(jsonString, LinkedHashMap.class);
        } catch (Exception e) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_CONVERT_TO_MAP, e);
        }
    }

    public static List convertToList(String jsonString) {
        try {
            return objectMapper.readValue(jsonString, ArrayList.class);
        } catch (Exception e) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_CONVERT_JSON_STRING_TO_LIST, e);
        }
    }


    public static void writeToJsonFile(Object object, File fileName) throws ServiceException {
        try {
            FilterProvider filter = new SimpleFilterProvider().addFilter(object.getClass().getName(), SimpleBeanPropertyFilter.serializeAllExcept()).setFailOnUnknownId(false);
            objectMapper.configure(SerializationFeature.INDENT_OUTPUT, true);
            objectMapper.writer(filter).writeValue(fileName, object);
        } catch (Exception e) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_CONVERT_TO_JSON, e);
        }
    }

    /*
    public static <T> T convertInputStreamToType(InputStream is, TypeReference typeReference) {
        try {
            return objectMapper.readValue(is, typeReference);
        } catch (Exception e) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_PARSE_JSON_FILE, e);
        }
    }
    */

    /**
     * @param incomingResponse
     * @param attributesToFetch
     * @return accepts object containing all fields and attributes list to filter
     * and returns only required fields filtering out the rest
     */
    public static Object filterJsonResponse(Object incomingResponse, Set<String> attributesToFetch) {
        Object filteredJson = null;
        String filterId = null;
        try {
            if (incomingResponse == null) {
                return null;
            }
            if (incomingResponse instanceof List && !((List) incomingResponse).isEmpty()) {
                filterId = ((List) incomingResponse).get(0).getClass().getName();
            } else {
                filterId = incomingResponse.getClass().getName();
            }
            // setFailOnUnknownId is set to false to avoid exception in case of fetching nested objects, the complete object is being returned now
            FilterProvider filters = new SimpleFilterProvider().addFilter(filterId, SimpleBeanPropertyFilter
                    .filterOutAllExcept(attributesToFetch)).setFailOnUnknownId(false);
            filteredJson = objectMapper.writer(filters).withDefaultPrettyPrinter().writeValueAsString(incomingResponse);
        } catch (Exception ex) {
            throw new ServiceException(ITAMConfigCommonErrorCode.UNABLE_TO_FILTER_ATTRIBUTES_FOR_JSON_RESPONSE, ex);
        }
        return filteredJson;
    }

    private static class FimFilteringIntrospector extends
            JacksonAnnotationIntrospector {
        @Override
        public Object findFilterId(Annotated a) {
            Object id = super.findFilterId(a);
            if (id == null) {
                //returning id as the fully qualified name of the class
                id = a.getName();
            }
            return id;
        }
    }
}