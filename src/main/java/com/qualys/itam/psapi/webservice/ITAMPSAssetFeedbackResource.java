package com.qualys.itam.psapi.webservice;

import com.qualys.itam.ps.common.pojo.AssetFeedbackPojo;
import com.qualys.itam.ps.common.schema.dto.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.repository.PSAssetFeedbackDetailsRepository;
import com.qualys.itam.psapi.response.AssetFeedbackStatusResponse;
import com.qualys.itam.psapi.service.AssetFeedbackService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;

@RestController
@Api(value = "APIs for customer feedback", description = "APIs to get ITAM Asset feedback", produces = "application/json"/*, consumes = "application/json"*/)
@Slf4j
public class ITAMPSAssetFeedbackResource {

    @Autowired
    private AssetFeedbackService assetFeedbackService;

    @Autowired
    private PSAssetFeedbackDetailsRepository psAssetFeedbackDetailsRepository;

    @ApiOperation(value = "API to submit the feedback ", produces = "application/json", response = Void.class,
            notes = "This API operation is used to get submit the feedback ")
   /*@ApiImplicitParams({
           @ApiImplicitParam(
                   name = "customerUUID", value = "Customer UUID", required = true,
                   dataType = "String", paramType = "header"),
           @ApiImplicitParam(
                   name = "assetUUID", value = "Passive Scan assetUUID scanned ",  required = true,
                   dataType = "String", paramType = "query"),
           @ApiImplicitParam(
                   name = "agrees", value = "Customer agrees with scanned result for ex true or false", required = true,
                   dataType = "boolean", paramType = "query"),
           @ApiImplicitParam(
                   name = "scannedOperatingSystem", value = "This is the scanned operating System name by qualys scanner",
                   dataType = "String", paramType = "query"),
           @ApiImplicitParam(
                   name = "scannedHardware", value = "This is the scanned operating System name by qualys scanner",
                   dataType = "String ", paramType = "query"),
           @ApiImplicitParam(
                   name = "suggestedOperatingSystem  ", value = "Suggested operating system name from feedback ",
                   dataType = "String", paramType = "query"),
           @ApiImplicitParam(
                   name = "suggestedHardware", value = "Suggested hardware name from feedback",
                   dataType = "String", paramType = "query"),
           @ApiImplicitParam(
                   name = "website", value = "website from feedback",
                   dataType = "String ", paramType = "query"),
           @ApiImplicitParam(
                   name = "comments", value = "comments from feedback",
                   dataType = "String", paramType = "query"),
           @ApiImplicitParam(
                   name = "pcapCaptured", value = "pcap captured for ex true or false",
                   dataType = "boolean", paramType = "query")
           *//*@ApiImplicitParam(
                   name = " pcapCommand ", value = "command from feedback",
                   dataType = "String", paramType = "query")*//*
   })*/
    @RequestMapping(value = "/submitfeedback", method = RequestMethod.POST)
    public ResponseEntity submitFeedback(@RequestHeader(name = "customerUUID") String customerUUID,
                                         @RequestParam(name = "assetUUID") String assetUUID,
                                         @RequestBody AssetFeedbackPojo assetFeedbackPojo) throws ParseException {

       try {
           assetFeedbackPojo.setCustomerUUID(customerUUID);
           String res = assetFeedbackService.submitFeedback(assetUUID, assetFeedbackPojo);

           return GenericRESTResponseHandler.generateResponseJSON(res, true);

       } catch(ParseException p){
           log.error(" Error occurred while submitting of feedback  " , p);
           return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while submitting of feedback ", HttpStatus.INTERNAL_SERVER_ERROR);
       }catch (Exception e){
           log.error(" Error occurred while submitting of feedback  " , e);
           return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while submitting the feedback ", HttpStatus.INTERNAL_SERVER_ERROR);
       }

    }


    @RequestMapping(value = "/viewfeedbackdetails", method = RequestMethod.GET)
    public ResponseEntity viewFeedbackDetails(@RequestHeader(name = "customerUUID") String customerUUID,
                                              @RequestParam(name = "assetUUID") String assetUUID) {
        AssetFeedbackDetails assetFeedbackDetails = new AssetFeedbackDetails();
        try {
            assetFeedbackDetails = psAssetFeedbackDetailsRepository.getAssetFeedbackDetails(customerUUID, assetUUID);
            if(assetFeedbackDetails == null){
                return GenericRESTResponseHandler.generateResponseJSON("No result found ", true);
            }

            return GenericRESTResponseHandler.generateResponseJSON(assetFeedbackDetails, true);

        }catch (ITAMCassandraException e){
            log.error(" Error occurred while fetching the asset feedback details " , e);
            return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while fetching the asset feedback details ", HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            log.error(" Error occurred while fetching the asset feedback details " , e);
            return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while fetching the asset feedback details ", HttpStatus.INTERNAL_SERVER_ERROR);
        }


    }

    @RequestMapping(value = "getfeedbackstatus", method=RequestMethod.GET)
    public ResponseEntity getFeedbackStatus(@RequestHeader(name = "customerUUID") String customerUUID,
                                            @RequestParam(name = "assetUUID") String assetUUID){

        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();
        try {

            assetFeedbackStatusResponse = assetFeedbackService.getAssetFeedbackDetails(customerUUID, assetUUID);

            return GenericRESTResponseHandler.generateResponseJSON(assetFeedbackStatusResponse, true);

        }catch (Exception e){
            return GenericRESTResponseHandler.generateErrorResponseJSON("error occurred while fetching feedback status" , HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }


}
