package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.elasticsearch.response.ResponseStatus;
import lombok.Data;
import org.elasticsearch.action.ActionResponse;

@Data
public class ElasticSearchCrudResponse {

    int statusCode;
    String message;
    ResponseStatus status;
    ActionResponse response;
    String[] indexNames;
    public String toString(){
        try {
            return new ObjectMapper().writeValueAsString(this);
        } catch (JsonProcessingException e) {
        }
        return "";
    }
}

