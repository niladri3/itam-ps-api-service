package com.qualys.itam.psapi.webservice;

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
                                         @RequestParam (name = "agrees") boolean agrees,
                                         @RequestParam(name = "scannedOperatingSystem", required = false) String scannedOperatingSystem,
                                         @RequestParam(name = "scannedHardware", required = false) String scannedHardware,
                                         @RequestParam(name = "suggestedOperatingSystem" , required = false) String  suggestedOperatingSystem ,
                                         @RequestParam(name = "suggestedHardware", required = false) String suggestedHardware,
                                         @RequestParam(name = "website", required = false) String website,
                                         @RequestParam(name = "comments", required = false) String comments,
                                         @RequestParam(name = "pcapCaptured" , defaultValue = "false") boolean pcapCaptured,
                                         @RequestParam(name = "pcapCommand", required = false) String pcapCommand
                                         ) throws ParseException {

       try {

           String res = assetFeedbackService.submitFeedback(customerUUID, assetUUID, agrees, scannedOperatingSystem, scannedHardware, suggestedOperatingSystem, suggestedHardware, website, comments, pcapCaptured, pcapCommand);

           return GenericRESTResponseHandler.generateResponseJSON(res, true);

       }catch (Exception e){
           return GenericRESTResponseHandler.generateResponseJSON(e.getMessage() , false);
       }

    }

}
