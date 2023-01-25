package com.qualys.itam.psapi.webservice;

import com.qualys.itam.ps.common.pojo.AssetFeedbackPojo;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetFeedbackDetailsRepository;
import com.qualys.itam.psapi.response.AssetFeedbackStatusResponse;
import com.qualys.itam.psapi.service.AssetFeedbackService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.util.concurrent.TimeUnit;

@RestController
@Slf4j
public class ITAMPSAssetFeedbackResource {

    @Autowired
    private AssetFeedbackService assetFeedbackService;

    @Autowired
    private PSAssetFeedbackDetailsRepository psAssetFeedbackDetailsRepository;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    @Operation(summary = "Api to submit feedback for particular customer and asset.")
    @RequestMapping(value = "/submitfeedback", method = RequestMethod.POST)
    public ResponseEntity submitFeedback(@RequestHeader(name = "customerUUID") String customerUUID,
                                         @RequestHeader(name = "assetUUID") String assetUUID,
                                         @RequestBody AssetFeedbackPojo assetFeedbackPojo) throws ParseException {
        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();

        long processingStartTime = System.nanoTime();
        monitoringConfig.getSubmitFeedbackApiCounter().increment();
       try {
           assetFeedbackPojo.setCustomerUUID(customerUUID);
           assetFeedbackStatusResponse = assetFeedbackService.submitFeedback(assetUUID, assetFeedbackPojo);

           return GenericRESTResponseHandler.generateResponseJSON(assetFeedbackStatusResponse, true);

       } catch(ParseException pe){
           log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, pe);
           return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while submitting of feedback ", HttpStatus.INTERNAL_SERVER_ERROR);
       }catch (Exception e){
           log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
           return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while submitting the feedback ", HttpStatus.INTERNAL_SERVER_ERROR);
       }finally {
           long processingTime = System.nanoTime() - processingStartTime;
           monitoringConfig.getSubmitFeedbackApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
       }

    }


    @RequestMapping(value = "/viewfeedbackdetails", method = RequestMethod.GET)
    public ResponseEntity viewFeedbackDetails(@RequestHeader(name = "customerUUID") String customerUUID,
                                              @RequestHeader(name = "assetUUID") String assetUUID) {
        AssetFeedbackDetails assetFeedbackDetails = new AssetFeedbackDetails();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getViewFeedbackDetailsApiCounter().increment();
        try {
            assetFeedbackDetails = psAssetFeedbackDetailsRepository.getAssetFeedbackDetails(customerUUID, assetUUID);
            if(assetFeedbackDetails == null){
                return GenericRESTResponseHandler.generateResponseJSON("No matching found ", true);
            }

            return GenericRESTResponseHandler.generateResponseJSON(assetFeedbackDetails, true);

        }catch (ITAMCassandraException e){
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while fetching the asset feedback details ", HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON("Error occurred while fetching the asset feedback details ", HttpStatus.INTERNAL_SERVER_ERROR);
        }finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getViewFeedbackDetailsApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }


    }

    @RequestMapping(value = "getfeedbackstatus", method=RequestMethod.GET)
    public ResponseEntity getFeedbackStatus(@RequestHeader(name = "customerUUID") String customerUUID,
                                            @RequestHeader(name = "assetUUID") String assetUUID){

        AssetFeedbackStatusResponse assetFeedbackStatusResponse = new AssetFeedbackStatusResponse();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getFeedbackStatusApiCounter.increment();
        try {

            assetFeedbackStatusResponse = assetFeedbackService.getAssetFeedbackStatus(customerUUID, assetUUID);

            return GenericRESTResponseHandler.generateResponseJSON(assetFeedbackStatusResponse, true);

        }catch (Exception e){
            log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON("error occurred while fetching feedback status for cus" , HttpStatus.INTERNAL_SERVER_ERROR);
        }finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getGetFeedbackStatusApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


}
