package com.qualys.itam.psapi.webservice;

import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.helper.TotalTrafficComparator;
import com.qualys.itam.psapi.provider.PaginationProvider;
import com.qualys.itam.psapi.response.ActiveAssetResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.response.TrafficDetailsFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServerFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFamilyFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFinalResponse;
import com.qualys.itam.psapi.service.DatastoreService;
import com.qualys.itam.psapi.service.TrafficListService;
import com.qualys.itam.psapi.util.Constants;
import com.qualys.itam.psapi.util.ElasticUtils;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.SanityValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.api.v1.0+json"})
@Slf4j
public class ITAMTrafficApiResource {

    @Autowired
    private TrafficListService trafficListService;

    @Autowired
    private DatastoreService datastoreService;

    @Autowired
    private ElasticUtils elasticUtils;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    private PaginationProvider paginationProvider;


    @RequestMapping(value = "/traffic/list", method = RequestMethod.GET)
    public ResponseEntity getTrafficDataForList(@RequestHeader(name = "customerUUID") String customerUUID,
                                                @RequestHeader(name = "userUUID", required = false) String userUUID,
                                                @RequestParam(name = "filter", required = false) String filter,
                                                @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                                @RequestParam(name = "pageSize", required = false) Integer pageSize,
                                                @RequestParam(name = "sort", required = false) String sort,
                                                @RequestParam(name = "startDate") String startDate,
                                                @RequestParam(name = "endDate") String endDate) {


        ListAPIResponse trafficListRes = new ListAPIResponse();
        long startProcessingTime = System.nanoTime();
        monitoringConfig.getListApiCounter().increment();
        log.debug("userUUID for /traffic/list API is " + userUUID);
        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
            }

            //String userUUID = "";
            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();

            trafficListRes = trafficListService.getTrafficDataForList(customerUUID, userUUID, filter, startPage, pageLimit, sort, startDate, endDate);

        } catch (Exception e) {
            log.error("Exception occurred while fetching TrafficDataForList page for customer [{}] is ", customerUUID, e);
        } finally {
            long durationProcessingTime = System.nanoTime() - startProcessingTime;
            monitoringConfig.getListApiTimer().record(durationProcessingTime, TimeUnit.NANOSECONDS);
        }

        return GenericRESTResponseHandler.generateResponseJSON(trafficListRes, false);
    }


    @RequestMapping(value = "traffic/totalUniqueAssets", method = RequestMethod.GET)
    public ResponseEntity getTotalUniqueAssetsInTrafficFlow(@RequestHeader(name = "customerUUID", required = true) String customerUUID,
                                                            @RequestHeader(name = "userUUID", required = false) String userUUID,
                                                            @RequestParam(name = "groupBy", required = false) String groupBy,
                                                            @RequestParam(name = "filter", required = false) String filter,
                                                            @RequestParam(name = "startDate") String startDate,
                                                            @RequestParam(name = "endDate") String endDate) {

        ElasticResult elasticResult = new ElasticResult();
        long startProcessingTime = System.nanoTime();
        if (groupBy == null || groupBy == "") {
            monitoringConfig.getTotalUniqueAssetApiTagCounter().increment(Constants.UNDERSCORE_BLANK_STR);
        } else {
            monitoringConfig.getTotalUniqueAssetApiTagCounter().increment(groupBy);
        }

        log.debug("userUUID for /traffic/totalUniqueAssets API is " + userUUID);

        try {
            SanityValidator.validateUUIDString(customerUUID);
            elasticResult = trafficListService.getTotalUniqueAssetsInTrafficFlow(customerUUID, userUUID, groupBy, filter, startDate, endDate);

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Exception occurred while fetching the total unique assets for customer [{}] is  ", customerUUID, e);
        } finally {
            long durationProcessingTime = System.nanoTime() - startProcessingTime;
            if (groupBy == null || groupBy == "") {
                monitoringConfig.getTotalUniqueAssetsApiTagTimer().record(Constants.UNDERSCORE_BLANK_STR, durationProcessingTime);
            } else {
                monitoringConfig.getTotalUniqueAssetsApiTagTimer().record(groupBy, durationProcessingTime);
            }
        }
        return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getCount(), false);
    }

    @RequestMapping(value = "/traffic/groupByCount", method = RequestMethod.GET)
    public ResponseEntity getGroupByCount(@RequestHeader(name = "customerUUID") String cusomerUUID,
                                          @RequestHeader(name = "userUUID", required = false) String userUUID,
                                          @RequestParam(name = "filter", required = false) String filter,
                                          @RequestParam(name = "groupByToken") String groupByToken,
                                          @RequestParam(name = "startDate") String startDate,
                                          @RequestParam(name = "endDate") String endDate,
                                          @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                          @RequestParam(name = "pageSize", required = false) Integer pageSize) {

        ElasticResult elasticResult = new ElasticResult();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getGroupByCountApiTagCounter().increment(groupByToken);

        log.debug("userUUID for /traffic/groupByCount API is " + userUUID);

        try {
            SanityValidator.validateUUIDString(cusomerUUID);
            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();

            elasticResult = trafficListService.getGroupByCount(cusomerUUID, userUUID, groupByToken, filter, startDate, endDate, startPage, pageLimit);

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Exception occurred while fetching groupBy count for customer [{}] and error is ", cusomerUUID, e);
        } finally {
            long timeElapsed = System.nanoTime() - processingStartTime;
            monitoringConfig.getGroupByCountApiTagTimer().record(groupByToken, timeElapsed);
        }

        return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getCount(), false);

    }


    @RequestMapping(value = "/traffic/details", method = RequestMethod.GET)
    public ResponseEntity getTrafficDetails(@RequestHeader(name = "customerUUID") String customerUUID,
                                            @RequestHeader(name = "userUUID", required = false) String userUUID,
                                            @RequestParam(name = "filter", required = false) String filter,
                                            @RequestParam(name = "startDate") String startDate,
                                            @RequestParam(name = "endDate") String endDate,
                                            @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                            @RequestParam(name = "pageSize", required = false) Integer pageSize) {

        if (pageNumber != null && pageSize != null) {
            try {
                SanityValidator.pageNumberPageSizeValidation(pageNumber, pageSize);
            } catch (Exception e) {
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
        }

        ElasticResult elasticResult = new ElasticResult();
        TrafficDetailsFinalResponse trafficDetailsFinalResponse = new TrafficDetailsFinalResponse();
        monitoringConfig.getTrafficDetailsApiCounter().increment();
        long processingStartTime = System.nanoTime();

        String[] fieldToIncludeStr = {Constants.SOURCE_DOT_ADDRESS, Constants.DESTIONATION_DOT_ADDRESS, Constants.DETECTED_SERVICE_STR, Constants.PROTOCOL_STR, Constants.START_TIME_STR,
                Constants.END_TIME_STR, Constants.RXBYTES_STR, Constants.TXBYTES_STR, Constants.DESTINATION_DOT_PORT, Constants.FLOW_COUNT_STR, Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.MAC_ADDRESS_STR,
                Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.MANUFACTURER_STR, Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.GATEWAY_IP_STR, Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.MAC_ADDRESS_STR,
                Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.MANUFACTURER_STR, Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.GATEWAY_IP_STR,
                Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.LABELS_STR, Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.LABELS_STR,
                Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.ASSET_STATUS_STR, Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.ASSET_STATUS_STR};


        String sort = "[{\"endTime\":\"desc\"}]";
        String statusFlag = Constants.TRAFFIC_DETAILS_STR;

        log.debug("userUUID for /traffic/details API is " + userUUID);

        try {
            SanityValidator.validateUUIDString(customerUUID);

            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();


            elasticResult = trafficListService.getTrafficDetails(customerUUID, userUUID, filter, fieldToIncludeStr, sort, startDate, endDate, startPage, pageLimit, statusFlag);
            trafficDetailsFinalResponse.getTrafficDetails().addAll(elasticResult.getTrafficDetailsList());
            trafficDetailsFinalResponse.setPaginationCount(elasticResult.getTotalCount());

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Exception occurred in getting assetDetails for customer : [{}], error message : [{}]", customerUUID, e.getMessage(), e);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficDetailsApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }

        return GenericRESTResponseHandler.generateResponseJSON(trafficDetailsFinalResponse, false);

    }

    @RequestMapping(value = "/traffic/serviceFamily", method = RequestMethod.GET)
    public ResponseEntity getServiceFamily(@RequestHeader(name = "customerUUID") String customerUUID,
                                           @RequestHeader(name = "userUUID", required = false) String userUUID,
                                           @RequestParam(name = "filter", required = false) String filter,
                                           @RequestParam(name = "groupBy") String groupBy,
                                           @RequestParam(name = "startDate") String startDate,
                                           @RequestParam(name = "endDate") String endDate,
                                           @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                           @RequestParam(name = "pageSize", required = false) Integer pageSize
    ) {

        ElasticResult elasticResult = new ElasticResult();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getServiceFamilyApiTagCounter().increment(groupBy);

        log.debug("userUUID for /traffic/serviceFamily API is " + userUUID);

        try {
            SanityValidator.validateUUIDString(customerUUID);
            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();

            elasticResult = trafficListService.getServiceFamily(customerUUID, userUUID, filter, groupBy, startDate, endDate, startPage, pageLimit);

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Exception occurred in getting getServiceFamily for customer : [{}], error message : [{}]", customerUUID, e.getMessage(), e);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getServiceFamilyApiTagTimer().record(groupBy, processingTime);
        }

        if (groupBy.equalsIgnoreCase(Constants.TRAFFIC_DOT_FAMILY_STR) || groupBy.equalsIgnoreCase(Constants.SERVICE_FAMILY_STR)) {
            return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getFamilyTotalBytesList(), false);
        } else if (groupBy.equalsIgnoreCase(Constants.TRAFFIC_DOT_SERVICE_STR) || groupBy.equalsIgnoreCase(Constants.DETECTED_SERVICE_STR)) {
            return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getDetectedServiceGrpByResList(), false);
        }

        return GenericRESTResponseHandler.generateResponseJSON("Group by is not supported", false);
    }


    @RequestMapping(value = "/traffic/volume", method = RequestMethod.GET)
    public ResponseEntity getTrafficVolume(@RequestHeader(name = "customerUUID") String customerUUID,
                                           @RequestHeader(name = "userUUID", required = false) String userUUID,
                                           @RequestParam(name = "filter", required = false) String filter,
                                           @RequestParam(name = "startDate") String startDate,
                                           @RequestParam(name = "endDate") String endDate,
                                           @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                           @RequestParam(name = "pageSize", required = false) Integer pageSize) {

        if (pageNumber != null && pageSize != null) {
            try {
                SanityValidator.pageNumberPageSizeValidation(pageNumber, pageSize);
            } catch (Exception e) {
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
        }

        ElasticResult elasticResult = new ElasticResult();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getTrafficVolumeApiCounter().increment();

        String[] fieldToIncludeStr = {Constants.START_TIME_STR, Constants.END_TIME_STR, Constants.RXBYTES_STR, Constants.TXBYTES_STR};

        String sort = "[{\"endTime\":\"desc\"}]";
        String statusFlag = Constants.TRAFFIC_VOLUME_STR;

        log.debug("userUUID for /traffic/volume API is " + userUUID);

        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (Exception e) {
                String errorMsg = e.getMessage();
                return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
            }

            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();

            elasticResult = trafficListService.getTrafficDetails(customerUUID, userUUID, filter, fieldToIncludeStr, sort, startDate, endDate, startPage, pageLimit, statusFlag);

        } catch (Exception e) {
            log.error("Exception occurred in getting assetDetails for customer : [{}], error message : [{}]", customerUUID, e.getMessage(), e);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficVolumeApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }

        return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getTrafficVolumeList(), false);

    }


    @RequestMapping(value = "/traffic/activeAsset", method = RequestMethod.GET)
    public ResponseEntity getActiveAsset(@RequestHeader(name = "customerUUID") String customerUUID,
                                         @RequestHeader(name = "userUUID", required = false) String userUUID,
                                         @RequestParam(name = "assetUUID") String assetUUID,
                                         @RequestParam(name = "startDate", required = false) String startDate,
                                         @RequestParam(name = "endTime", required = false) String endDate) {

        ActiveAssetResponse activeAssetResponse = new ActiveAssetResponse();
        log.debug("userUUID for /traffic/activeAsset API is " + userUUID);
        long processingStartTime = System.nanoTime();
        monitoringConfig.getActiveAssetApiCounter().increment();

        try {
            SanityValidator.validateUUIDString(customerUUID);
            // start and end date is not passing because i don't thing its needed need to clear this out after discussion
            activeAssetResponse = datastoreService.getActiveAsset(customerUUID, assetUUID);

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Error Occurred while fetching the getActiveAssets for customer [{}] is ", customerUUID, e);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getActiveAssetApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }

        return GenericRESTResponseHandler.generateResponseJSON(activeAssetResponse, false);

    }


    @RequestMapping(value = "/traffic/groupBy", method = RequestMethod.GET)
    public ResponseEntity groupBy(@RequestHeader(name = "customerUUID") String customerUUID,
                                  @RequestHeader(name = "userUUID", required = false) String userUUID,
                                  @RequestParam(name = "filter", required = false) String filter,
                                  @RequestParam(name = "groupByToken") String groupByToken,
                                  @RequestParam(name = "startDate") String startDate,
                                  @RequestParam(name = "endDate") String endDate,
                                  @RequestParam(name = "pageNumber", required = false) Integer pageNumber,
                                  @RequestParam(name = "pageSize", required = false) Integer pageSize) {


        ElasticResult elasticResult = new ElasticResult();
        log.debug("userUUID for /traffic/groupBy API is " + userUUID);
        long processingStartTime = System.nanoTime();
        monitoringConfig.getGroupByApiTagCounter().increment(groupByToken);
        try {
            SanityValidator.validateUUIDString(customerUUID);
            int startPage = 0;
            int pageLimit = 10;
            if (pageNumber != null)
                startPage = pageNumber.intValue();

            if (pageSize != null)
                pageLimit = pageSize.intValue();

            elasticResult = trafficListService.getGroupByResult(customerUUID, userUUID, filter, groupByToken, startDate, endDate, startPage, pageLimit);


            if (groupByToken.equalsIgnoreCase(Constants.SERVER_STR)) {
                Collections.sort(elasticResult.getGroupByServerFinalResponse().getGroupByServerList(), new TotalTrafficComparator());
                GroupByServerFinalResponse groupByServerFinalResponse = paginationProvider.getPaginatedResultForGrpByServer(elasticResult.getGroupByServerFinalResponse().getGroupByServerList(), startPage, pageLimit);
                return GenericRESTResponseHandler.generateResponseJSON(groupByServerFinalResponse, false);
            } else if (groupByToken.equalsIgnoreCase(Constants.TRAFFIC_DOT_SERVICE_STR)) {
                Collections.sort(elasticResult.getGroupByServiceFinalResponse().getGroupByServiceList(), new TotalTrafficComparator());
                GroupByServiceFinalResponse groupByServiceFinalResponse = paginationProvider.getPaginatedResultForGrpByService(elasticResult.getGroupByServiceFinalResponse().getGroupByServiceList(), startPage, pageLimit);
                return GenericRESTResponseHandler.generateResponseJSON(groupByServiceFinalResponse, false);
            } else if (groupByToken.equalsIgnoreCase(Constants.TRAFFIC_DOT_FAMILY_STR)) {
                Collections.sort(elasticResult.getGroupByServiceFamilyFinalResponse().getGroupByFamilyList(), new TotalTrafficComparator());
                GroupByServiceFamilyFinalResponse groupByFamilyFinalResponse = paginationProvider.getPaginatedResultForGrpByFamily(elasticResult.getGroupByServiceFamilyFinalResponse().getGroupByFamilyList(), startPage, pageLimit);
                return GenericRESTResponseHandler.generateResponseJSON(groupByFamilyFinalResponse, false);
            }

        } catch (ValidationException e) {
            String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
            log.error(errorMsg, e);
            return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Exception occurred in getting getGroupByResult for customer : [{}], error message : [{}]", customerUUID, e.getMessage(), e);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getGroupByApiTagTimer().record(groupByToken, processingTime);
        }

        return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getGroupByServerFinalResponse(), false);

    }

}
