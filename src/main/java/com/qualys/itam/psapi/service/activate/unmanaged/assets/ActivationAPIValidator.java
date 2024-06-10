package com.qualys.itam.psapi.service.activate.unmanaged.assets;

import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetIPWrapper;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import lombok.extern.slf4j.Slf4j;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
@Service
@Slf4j
public class ActivationAPIValidator {
    public static final Integer MAX_ASSET_ACTIVATION_ALLOWED=100;
    public ResponseEntity validateAssetActivationDetailsAPIRequest(String customerUUID, List<String> assetUUIDs,
                                                                   Long subscriptionId, Long userId,String userRole,
                                                                   List<String> assignedModules){

        if(!validateRequireField(customerUUID))
            return GenericRESTResponseHandler.generateErrorResponseJSON("customerUUID is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(assetUUIDs))
            return GenericRESTResponseHandler.generateErrorResponseJSON("assetUUID is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(subscriptionId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("subscriptionId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userRole))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userRole is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(assignedModules))
            return GenericRESTResponseHandler.generateErrorResponseJSON("assignedModules is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(assetUUIDs.size()>MAX_ASSET_ACTIVATION_ALLOWED)
            return GenericRESTResponseHandler.generateErrorResponseJSON("Max 100 assets are allowed to be activated at a time",
                    HttpStatus.INTERNAL_SERVER_ERROR);
    return null;
    }
    public ResponseEntity validateAddIPAPIRequest(String customerUUID, List<AssetIPWrapper> assetDetailsList,
                                                                   Long subscriptionId, Long userId, String userRole,
                                                                   Long networkId, Long assetGroupId,
                                                                   List<String> modules, List<String> trackingMethods){

        if(!validateRequireField(customerUUID))
            return GenericRESTResponseHandler.generateErrorResponseJSON("customerUUID is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(CollectionUtils.isEmpty(assetDetailsList))
            return GenericRESTResponseHandler.generateErrorResponseJSON("assetDetailsList is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(subscriptionId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("subscriptionId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userRole))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userRole is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if((validateRequireField(userRole) && !"Manager".equalsIgnoreCase(userRole)) && !validateRequireField(assetGroupId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("assetGroupId is required for Non-Manager role",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(networkId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("networkId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(modules))
            return GenericRESTResponseHandler.generateErrorResponseJSON("assignedModules is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(trackingMethods))
            return GenericRESTResponseHandler.generateErrorResponseJSON("trackingMethods is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(assetDetailsList.size()>MAX_ASSET_ACTIVATION_ALLOWED)
            return GenericRESTResponseHandler.generateErrorResponseJSON("Max 100 assets are allowed to be activated at a time",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        return null;
    }
    public ResponseEntity validateAGAPIRequest(Long subscriptionId, Long userId,String userRole,
                                               Long networkId){
        if(!validateRequireField(subscriptionId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("subscriptionId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(userRole))
            return GenericRESTResponseHandler.generateErrorResponseJSON("userRole is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        if(!validateRequireField(networkId))
            return GenericRESTResponseHandler.generateErrorResponseJSON("networkId is a required field",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        return null;
    }
    public boolean validateRequireField(String field){
        if(StringUtils.hasLength(field)){
            return true;
        }
        return false;
    }
    public boolean validateRequireField(Long field){
        if(field!=null){
            return true;
        }
        return false;
    }
    public boolean validateRequireField(List<String> field){
        if(!CollectionUtils.isEmpty(field)){
            return true;
        }
        return false;
    }

    public String getAGMSErrorText(Exception e){
        String err=e.getMessage().split(": ")[1];

        JSONParser jsonParser=new JSONParser();
        JSONArray jsonArray= null;
        try {
            jsonArray = (JSONArray) jsonParser.parse(err);
        } catch (ParseException parseException) {
            log.error("Error while parsing the AGMS exception message",e);
        }
        return ((JSONObject)jsonArray.get(0)).get("errorMessage").toString();
    }
}
