package com.qualys.itam.psapi.webservice.activate.unmanaged.assets;

import com.qualys.itam.psapi.config.ActivateAssetConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetIPWrapper;
import com.qualys.itam.psapi.service.activate.unmanaged.assets.ActivationAPIValidator;
import com.qualys.itam.psapi.service.activate.unmanaged.assets.AssetActivationService;
import com.qualys.itam.psapi.util.AGMSApiUtil;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.ITAMApiServiceErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/asset", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})

@Slf4j
public class AssetActivationResource {


    AssetActivationService assetActivationService;
    ActivationAPIValidator validator;
    AGMSApiUtil agmsApiUtil;

    ITAMPSApiMonitoringConfig monitoringConfig;
    public AssetActivationResource(@Autowired AssetActivationService assetActivationService,
                                   @Autowired  ActivationAPIValidator validator,
                                   @Autowired AGMSApiUtil agmsApiUtil,
                                   @Autowired ITAMPSApiMonitoringConfig monitoringConfig){
        this.assetActivationService=assetActivationService;
        this.validator=validator;
        this.agmsApiUtil=agmsApiUtil;
        this.monitoringConfig=monitoringConfig;

    }
    @Operation(summary = "Get API for fetching required details for unmanaged asset activation.GET API for fetching details required to populate asset activation form")
    @RequestMapping(value = "/activationdetails", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssetActivationDetails(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "assetUUIDs") List<String> assetUUIDs,
            @RequestHeader(name = "subscriptionId") Long subscriptionId,
            @RequestHeader(name = "userId") Long userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "assignedModules") List<String> assignedModules) {
        ResponseEntity responseEntity;
    try {
        responseEntity= validator.validateAssetActivationDetailsAPIRequest(customerUUID,assetUUIDs,subscriptionId,
                userId,userRole,assignedModules);
        if(responseEntity==null)
            responseEntity= GenericRESTResponseHandler.generateResponseJSON(assetActivationService.getAssetActivationDetails(customerUUID, assetUUIDs,
                subscriptionId, userId, userRole,assignedModules), null, false);
    }catch (ServiceException e){
        log.error("Failed, something went wrong while processing the request for /activationdetails,",e);
        responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }catch (Exception e){
        responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(agmsApiUtil.getAGMSErrorText(e), HttpStatus.INTERNAL_SERVER_ERROR);
    }
    return responseEntity;
    }

    @RequestMapping(value = "/assetgroups", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssignedAGByNetwork(
            @RequestHeader(name = "subscriptionId") Long subscriptionId,
            @RequestHeader(name = "userId") Long userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "networkId") Long networkId) {
        ResponseEntity responseEntity;
        try {
            responseEntity=validator.validateAGAPIRequest(subscriptionId, userId,userRole,networkId);
            if(responseEntity==null)
                responseEntity= GenericRESTResponseHandler.generateResponseJSON(assetActivationService.getAssignedAssetGroups(
                    subscriptionId, userId,userRole,networkId), null, false);
        }catch (ServiceException e){
            log.error(e.getMessage());
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(agmsApiUtil.getAGMSErrorText(e), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }

    
    @Operation(summary = "POST API for adding ip to modules/ activating unmanaged asset . POST API for adding ip to modules/ activating unmanaged asset")

    @RequestMapping(value = "/addIptoModules", method = RequestMethod.POST)
    @ResponseBody
    public ResponseEntity addIptoModules(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestBody List<AssetIPWrapper> assetIPWrapperList,
            @RequestHeader(name = "subscriptionId") Long subscriptionId,
            @RequestHeader(name = "userId") Long userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "networkId") Long networkId,
            @RequestParam(required = false,name = "assetGroupId") Long assetGroupId,
            @RequestParam(name = "modules") List<String> modules,
            @RequestParam(name = "trackingMethods") List<String> trackingMethods) {
        ResponseEntity responseEntity;
        try {
            responseEntity= validator.validateAddIPAPIRequest(customerUUID, assetIPWrapperList,
                    subscriptionId, userId, userRole, networkId, assetGroupId, modules, trackingMethods);
            if(responseEntity==null) {
                if (!ActivateAssetConfig.MANAGER_ROLE.equalsIgnoreCase(userRole) && assetGroupId == -1)
                    throw new ServiceException(ITAMApiServiceErrorCode.VALIDATION_FAILED_ADD_IP_API, userRole);
                responseEntity = GenericRESTResponseHandler.generateResponseJSON(assetActivationService.
                        addIPsToModules(customerUUID, assetIPWrapperList,
                                subscriptionId, userId, userRole, networkId, assetGroupId, modules, trackingMethods), null, false);
                monitoringConfig.totalNumberOfAssetsActivated.increment();
            }
        }catch (ServiceException e){
            monitoringConfig.totalNumberOfAssetsActivationFailed.increment();
            log.error(e.getMessage());
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            monitoringConfig.totalNumberOfAssetsActivationFailed.increment();
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(agmsApiUtil.getAGMSErrorText(e), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }
}