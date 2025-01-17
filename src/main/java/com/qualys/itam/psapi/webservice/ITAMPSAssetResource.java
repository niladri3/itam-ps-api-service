package com.qualys.itam.psapi.webservice;


import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.PlatformException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsNetworkInformation;
import com.qualys.itam.psapi.response.CapsAgentResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.PassiveScannerListResponseEntry;
import com.qualys.itam.psapi.service.DatastoreService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.SanityValidator;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;


@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})
@Slf4j
public class ITAMPSAssetResource {

    private static final String DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL = "5m";
    private static final String DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD = "startTime";
    @Autowired
    private DatastoreService datastoreService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    ElasticSearchService elasticSearchService;

    @Autowired
    ElasticSearchConfig esConfig;

    private static final String COUNT = "count";
    private static final String BUCKET_COUNT = "bucket-count";

    private static final String DEFAULT_ASSETS_SEARCH_SORT_STRING = "[{\"inventory\":\"desc\"}]"; // TODO

    private static final Long DEFAULT_PAGE_NUMBER = 0l;
    private static final Long DEFAULT_PAGE_SIZE = -1l;


    @RequestMapping(value = "/itampsassetdetails/networkinformation", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsNetworkInformation(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID", required = true) String assetUUID) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getNetworkInformationAPiCounter().increment();

        try {
            /*
            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
            */
            try {

                ITAMPSAssetDetailsNetworkInformation itampsAssetDetailsNetworkInformation = datastoreService.getITAMPSAssetDetailsNetworkInformation(customerUUID, assetUUID);

                return GenericRESTResponseHandler.generateResponseJSON(itampsAssetDetailsNetworkInformation, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving network information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving network information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving network information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getNetworkInformationApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


    @Operation(summary = "Get traffic volume information for a given customer and assetUUID.")
    @RequestMapping(value = "/itampsassetdetails/trafficvolume", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsTrafficSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "dateField", required = false) String dateField,
            @RequestParam(name = "groupBy") List<String> groupByList,
            @RequestParam(name = "interval", required = false) String interval,
            @RequestParam(name = "startDate") String startTS,
            @RequestParam(name = "endDate") String endTs) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getTrafficVolumeApiCounter().increment();

        try {

            try {

                if (StringUtils.isEmpty(interval)) {
                    interval = DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL;
                }
                if (StringUtils.isEmpty(dateField)) {
                    dateField = DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD;
                }
                Map<String, List<List>> trafficVolume = datastoreService.getITAMPSAssetDetailsTrafficVolume(customerUUID, assetUUID, filter, dateField, groupByList, interval, startTS, endTs);

                return GenericRESTResponseHandler.generateResponseJSON(trafficVolume, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception e) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", e.getMessage(), e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficVolumeApiTagTimer().record(String.valueOf(groupByList), processingTime);
        }
    }


    @Operation(summary = "Get traffic information for a given customer and assetUUID.")
    @RequestMapping(value = "/itampsassetdetails/traffictable", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsTrafficTable(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "startDate", required = false) String startTS,
            @RequestParam(name = "endDate", required = false) String endTs) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getTrafficTableApiCounter().increment();

        try {

            try {

                List<GenericGroupByIdResponseEntry> groupByIdResponseEntries = datastoreService.trafficTable(customerUUID, assetUUID, filter, startTS, endTs);

                return GenericRESTResponseHandler.generateResponseJSON(groupByIdResponseEntries, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficTableApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }

    @Operation(summary = "Get total traffic information for a given customer and assetUUID.")

    @RequestMapping(value = "/itampsassetdetails/totaltraffic", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetAggregatedValues(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "groupBy", required = false) List<String> groupBy,
            @RequestParam(name = "startDate", required = false) String startTS,
            @RequestParam(name = "endDate", required = false) String endTs) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getTotalTrafficApiTagCounter().increment(String.valueOf(groupBy));

        try {

            try {

                ElasticResult elasticResult = datastoreService.countQueryForDiffAggTypes(customerUUID, assetUUID, filter, groupBy, startTS, endTs);

                return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getGenericCount(), false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTotalTrafficApiTagTimer().record(String.valueOf(groupBy), processingTime);
        }
    }


    @Operation(summary = "Get passive scanner information for a given customer and assetUuid.This API operation is used to get passive scanner the asset. ")
    @RequestMapping(value = "/itampsassetdetails/passivescanners", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssetScannerSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getPassiveScannerApiCounter().increment();

        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
            try {
                SanityValidator.validateUUIDString(assetUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate assetUuid. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

            try {
                List<PassiveScannerListResponseEntry> passiveScannerListResponseEntries = datastoreService.getAssetScannerDetails(customerUUID, assetUUID);
                if (CollectionUtils.isEmpty(passiveScannerListResponseEntries)) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching passive sensors found for the asset.", HttpStatus.NOT_FOUND);
                }
                return GenericRESTResponseHandler.generateResponseJSON(passiveScannerListResponseEntries, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving passive sensor information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving passive sensor information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving passive sensor information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getPassiveScannerApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }

    @Operation(summary = "Get CAPS information for a given customer and assetUuid.This API operation is used to get CAPS asset. ")
    @RequestMapping(value = "/itampsassetdetails/caps", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssetCAPSSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getCapsApiCounter().increment();

        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
            try {
                SanityValidator.validateUUIDString(assetUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate assetUuid. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

            try {
                CapsAgentResponse capsAgentResponse = datastoreService.getCapsDetails(customerUUID, assetUUID);
                if (null == capsAgentResponse) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching CAPS agent found for the asset.", HttpStatus.NOT_FOUND);
                }
                return GenericRESTResponseHandler.generateResponseJSON(capsAgentResponse, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving caps information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving caps information, Error Message: [{}]", exception.getMessage(), exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving caps information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getCapsApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }

}
