package com.qualys.itam.psapi.webservice.activate.unmanaged.assets;

import com.qualys.itam.psapi.config.ActivateAssetConfig;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetActivationDetails;
import com.qualys.itam.psapi.service.activate.unmanaged.assets.AssetActivationService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.ITAMApiServiceErrorCode;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/asset", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})
@Api
@Slf4j
public class AssetActivationResource {


    AssetActivationService assetActivationService;

    public AssetActivationResource(@Autowired AssetActivationService assetActivationService){
        this.assetActivationService=assetActivationService;
    }
    @ApiOperation(value = "Get API for fetching required details for unmanaged asset activation ", produces = "application/json",
            response = AssetActivationDetails.class,
            notes = "GET API for fetching details required to populate asset activation form")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Asset UUID",required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "subscriptionId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userRole",required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "assignedModules", value = "assignedModules",required = true,
                    dataType = "string", paramType = "query",allowMultiple = true)
    })
    @RequestMapping(value = "/activationdetails", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssetActivationDetails(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "assetUUID") String assetUUID,
            @RequestHeader(name = "subscriptionId") Integer subscriptionId,
            @RequestHeader(name = "userId") Integer userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "assignedModules") List<String> assignedModules) {
        ResponseEntity responseEntity;
    try {

        responseEntity= GenericRESTResponseHandler.generateResponseJSON(assetActivationService.getAssetActivationDetails(customerUUID, assetUUID,
                subscriptionId, userId, userRole,assignedModules), null, false);
    }catch (Exception e){
        log.error(e.getMessage());
        responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
    return responseEntity;
    }
    @ApiOperation(value = "Get API for fetching required details for unmanaged asset activation ", produces = "application/json",
            response = AssetActivationDetails.class,
            notes = "GET API for fetching details required to populate asset activation form")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "subscriptionId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userRole",required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "assignedModules", value = "assignedModules",required = true,
                    dataType = "string", paramType = "query",allowMultiple = true)
    })
    @RequestMapping(value = "/assetgroups", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssignedAGByNetwork(
            @RequestHeader(name = "subscriptionId") Integer subscriptionId,
            @RequestHeader(name = "userId") Integer userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "networkId") Integer networkId) {
        ResponseEntity responseEntity;
        try {

            responseEntity= GenericRESTResponseHandler.generateResponseJSON(assetActivationService.getAssignedAssetGroups(
                    subscriptionId, userId,userRole,networkId), null, false);
        }catch (Exception e){
            log.error(e.getMessage());
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }
    @ApiOperation(value = "POST API for adding ip to modules/ activating unmanaged asset ", produces = "application/json",
            response = AssetActivationDetails.class,
            notes = "POST API for adding ip to modules/ activating unmanaged asset")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Asset UUID",required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "subscriptionId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userId",required = true,
                    dataType = "int", paramType = "header"),
            @ApiImplicitParam(
                    name = "userRole",required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "networkId",required = true,
                    dataType = "int", paramType = "query"),
            @ApiImplicitParam(
                    name = "assetGroupId",defaultValue = "-1",
                    dataType = "int", paramType = "query"),
            @ApiImplicitParam(
                    name = "ips", value = "ips",required = true,
                    dataType = "string", paramType = "query"),
            @ApiImplicitParam(
                    name = "modules", value = "modules",required = true,
                    dataType = "string", paramType = "query",example = "VM,PC,SCA,etc",allowMultiple = true),
            @ApiImplicitParam(
                    name = "trackingMethods", value = "trackingMethods",required = true,
                    dataType = "string", paramType = "query",example = "IP,DNS,NETBIOS,etc",allowMultiple = true)
    })
    @RequestMapping(value = "/addIptoModules", method = RequestMethod.POST)
    @ResponseBody
    public ResponseEntity addIptoModules(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "assetUUID") String assetUUID,
            @RequestHeader(name = "subscriptionId") Integer subscriptionId,
            @RequestHeader(name = "userId") Integer userId,
            @RequestParam(name = "userRole") String userRole,
            @RequestParam(name = "networkId") Integer networkId,
            @RequestParam(name = "assetGroupId") Integer assetGroupId,
            @RequestParam(name = "ips") String ips,
            @RequestParam(name = "modules") List<String> modules,
            @RequestParam(name = "trackingMethods") List<String> trackingMethods) {
        ResponseEntity responseEntity;
        try {
            //TODO; test this validation.
            if(!ActivateAssetConfig.MANAGER_ROLE.equalsIgnoreCase(userRole) && assetGroupId==-1)
                throw new ServiceException(ITAMApiServiceErrorCode.VALIDATION_FAILED_ADD_IP_API, userRole);
            responseEntity= GenericRESTResponseHandler.generateResponseJSON(assetActivationService.
                    addIPsToModules(customerUUID, assetUUID,
                    subscriptionId, userId, userRole,networkId,assetGroupId,ips,modules,trackingMethods), null, false);
        }catch (Exception e){
            log.error(e.getMessage());
            responseEntity= GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }

}