package com.qualys.itam.psapi.webservice;

import com.codahale.metrics.Timer;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.constants.MigrationStatusEnum;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.PlatformException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.Cassandra.*;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.model.elasticsearch.ScannerInfo;
import com.qualys.itam.psapi.response.*;
import com.qualys.itam.psapi.response.migration.MigrationResponse;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.service.DatastoreService;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.SanityValidator;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;


@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})
@Api(value = "APIs to get the ITAM Passive Scan Asset data (OS and Hardware) based on the filter", description = "APIs to get ITAM Passive Scan Asset data (OS and Hardware) based on the filter data", produces = "application/json", consumes = "application/json")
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

    @ApiOperation(value = "Get ITAM asset data for a given customer and search criteria.", produces = "application/json", response = ITAMPSAssetSearchResult.class,
            notes = "This API operation is used to get ITAM asset data for given customer after applying given filter. " +
                    "User can specify starting page number and page size. Response data will be sorted on sort field.")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "userUUID", value = "User UUID",
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "filter", value = "Filter criteria to list assets e.g. netbiosName: 'acme' AND name: 'acme.qualys.com'",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageNumber", value = "Page Number, start from zero e.g. 2",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageSize", value = "Limit number of rows to be returned per page, default is 10  e.g. 50",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"operatingSystem.category\":\"asc\"}]",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which all asset details will be retrieved",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which all asset details will be retrieved",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassets", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetData(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "userUUID", required = false) String userUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate) {

        Timer.Context context = null;
        long processingStartTime = System.nanoTime();
        try {

            monitoringConfig.getItamPsAssetApiCounter().increment();
           // Logic to make typingConfidence caseInsensitive and introduced unidentified bucket in typingConfidence

            if(filter != null){
                if(filter.contains("typingConfidence")) {
                    filter = elasticSearchService.modifyFiltQryToHandleUnidentifiedBkt( filter );

                }

            }

            /*// TODO : Validations?

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
            }*/

            try {

                int startPage = 0;
                int pageLimit = 10;
                if (pageNumber != null)
                    startPage = pageNumber.intValue();

                if (pageSize != null)
                    pageLimit = pageSize.intValue();

                if (StringUtils.isEmpty(sort)) {
                    sort = DEFAULT_ASSETS_SEARCH_SORT_STRING;
                }
                ITAMPSAssetSearchResponse ITAMPSAssetSearchResponse = datastoreService.paginationSearch(customerUUID,userUUID, filter, startPage, pageLimit, sort, startDate, endDate);
                long totalCount = ITAMPSAssetSearchResponse.getTotalCount();
                List<ITAMPSAssetSearchResult> itamPSAssetSearchResults = ITAMPSAssetSearchResponse.getItamPSAssetSearchResults();

                if (totalCount == 0) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching passive scanned assets found.", HttpStatus.NOT_FOUND);
                }
                MultiValueMap<String, String> header = new LinkedMultiValueMap<>();
                List<String> valueList = new ArrayList<>();
                valueList.add(totalCount + "");
                header.put(COUNT, valueList);


                ResponseEntity responseEntity = GenericRESTResponseHandler.generateResponseJSON(itamPSAssetSearchResults, header, false);

                log.info("ITAM-API_SERVICE Response --> [{}]", responseEntity.toString()); // TODO : Check readable?


                return responseEntity;

            } catch (ServiceException exception) {
                log.error("Error while searching for assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while searching for assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (ITAMCassandraException exception) {
                log.error("Error while searching for assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while searching for assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getItamPsAssetApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


    @ApiOperation(value = "Get count of assets for given customer and search criteria.", produces = "application/json", response = Void.class,
            notes = "This API operation is used to get count of assets for given customer after applying given filter. " +
                    "Assets will be bucketed based on given group by fields. User can limit number of buckets using limit. " +
                    "Response data will be sorted on sort field. Sort fields which are not part of group by fields will be ignored.")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "userUUID", value = "User UUID",
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "filter", value = "Filter criteria to list assets",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "groupBy", value = "groupBy parameter ",
                    dataType = "List<String>", paramType = "query"),
            @ApiImplicitParam(
                    name = "limit", value = "Limit number of rows to be returned e.g. 5",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"hardware.manufacturer\":\"asc\"}]",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "interval", value = "GroupBy interval for date fields. Valid values are y(year), q(quarter), M(month), w(week), d(day), h(hour), m(minute), s(second) e.g. 1d",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which counts will be calculated",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which counts will be calculated",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageNumber", value = "Page Number, start from zero e.g. 2",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageSize", value = "Limit number of rows to be returned per page, default is -1  e.g. 50.Setting pageSize to -1 will get all the records",
                    dataType = "Number", paramType = "query")
    })
    @RequestMapping(value = "/itampsassets/count", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDataCount(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "userUUID",required = false) String userUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "groupBy", required = false) String groupBy,
            @RequestParam(name = "limit", required = false) Number limit,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "interval", required = false) String interval,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize) {

        if(pageNumber==null)
            pageNumber=DEFAULT_PAGE_NUMBER;
        if(pageSize==null)
            pageSize=DEFAULT_PAGE_SIZE;

        long processingStartTime = System.nanoTime();
        if(groupBy == null || groupBy == ""){
            monitoringConfig.getCountApiCounter().increment(Constants.UNDERSCORE_BLANK_STR);
        }else {
            monitoringConfig.getCountApiCounter().increment(groupBy);
        }
        List<String > groupByList = new ArrayList<>();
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

            // Logic to make typingConfidence caseInsensitive and introduced unidentified bucket in typingConfidence

            if(filter != null){
                if(filter.contains("typingConfidence")) {
                   filter = elasticSearchService.modifyFiltQryToHandleUnidentifiedBkt( filter );

                }

            }

            try {

                Map<String, Long> result_Map;

                if( groupBy != null ) {
                    groupByList.add(groupBy);
                }

                ElasticResult elasticResult = datastoreService.countQuery(customerUUID, userUUID, filter, groupByList, limit, sort, interval, startDate, endDate, pageNumber.longValue(), pageSize.longValue());

                long totalCount = elasticResult.getTotalCount();
                long bucketCount = elasticResult.getBucketCount();

                MultiValueMap<String, String> header = new LinkedMultiValueMap<>();
                List<String> valueList = new ArrayList<>();
                valueList.add(totalCount + "");
                header.put(COUNT, valueList);

                valueList = new ArrayList<>();
                valueList.add(bucketCount + "");
                header.put(BUCKET_COUNT, valueList);

                return GenericRESTResponseHandler.generateResponseJSON(elasticResult.getCount(), header, false);
            } catch (ServiceException exception) {
                log.error("Error while counting passive scan assets. for customerUUID [{}] and userUUID [{}]", customerUUID,userUUID,exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while counting passive scan assets. for customerUUID [{}] and userUUID [{}]", customerUUID,userUUID,exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while counting passive scan assets. for customerUUID [{}] and userUUID [{}]", customerUUID,userUUID,exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            // Since in thi api group by is optional so it was throwing exception in case of groupBy as null
            if(groupBy == null || groupBy == ""){
                monitoringConfig.getCountApiTagTimer().record(Constants.UNDERSCORE_BLANK_STR, processingTime);
            }else{
                monitoringConfig.getCountApiTagTimer().record(groupBy, processingTime);
            }

        }
    }


    @ApiOperation(value = "Get asset information with count grouped by Asset information for given customer and search criteria.", produces = "application/json", response = GenericGroupByIdResponseEntry.class,
            notes = "This API operation is used to get asset information along with the count of assets grouped by asset information, for a given customer after applying given filter. " +
                    "Assets will be bucketed based on the group by token. User can limit number of buckets using limit. " +
                    "Response data will be sorted on sort field. Sort fields which are not part of group by fields will be ignored.")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "userUUID", value = "User UUID",
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "groupByToken", value = "asset field on which to apply group-by", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Filter criteria to list assets",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "limit", value = "Limit number of rows to be returned e.g. 5",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"openPorts.port\":\"asc\"}]",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which groupby will be happen",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which groupby will be happen",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageNumber", value = "Page Number, start from zero e.g. 2",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageSize", value = "Limit number of rows to be returned per page, default is -1  e.g. 50.Setting pageSize to -1 will get all the records",
                    dataType = "Number", paramType = "query")
    })
    @RequestMapping(value = "/itampsassets/groupByAssetInfo", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDataWithCountGroupByAssetToken(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "userUUID",required = false) String userUUID,
            @RequestParam(name = "groupByToken", required = true) String groupByToken,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "limit", required = false) Number limit,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize) {

        if(pageNumber==null)
            pageNumber=DEFAULT_PAGE_NUMBER;
        if(pageSize==null)
            pageSize=DEFAULT_PAGE_SIZE;
        long processingStartTime = System.nanoTime();
        monitoringConfig.getGroupByAssetInfoCounter().increment(groupByToken);
        try {
            ITAMGrpByResponse itamGrpByResponse = datastoreService.groupByAssetInfo(customerUUID,userUUID, groupByToken, filter, limit, sort, startDate, endDate, pageNumber.longValue(), pageSize.longValue());
            List<GenericGroupByIdResponseEntry> groupByIdResponseList = itamGrpByResponse.getGenericGroupByIdResponseEntries();

            long totalCount = itamGrpByResponse.getTotalCount();
            long bucketCount = itamGrpByResponse.getBucketCount();

            if (totalCount == 0) {
                return GenericRESTResponseHandler.generateErrorResponseJSON("No matching assets found.", HttpStatus.NOT_FOUND);
            }

            MultiValueMap<String, String> header = new LinkedMultiValueMap<>();
            List<String> valueList = new ArrayList<>();
            valueList.add(totalCount + "");
            header.put(COUNT, valueList);

            valueList = new ArrayList<>();
            valueList.add(bucketCount + "");
            header.put(BUCKET_COUNT, valueList);

            return GenericRESTResponseHandler.generateResponseJSON(groupByIdResponseList, header, false);
        } catch (ServiceException exception) {
            log.error("Error while performing aggregation on operating system name", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (PlatformException exception) {
            log.error("Error while performing aggregation on operating system name", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception exception) {
            log.error("while performing aggregation on operating system name", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getGroupByAssetInfoTagTimer().record(groupByToken, processingTime);
        }
    }


    @ApiOperation(value = "Get asset summary for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsAssetSummary.class,
            notes = "This API operation is used to get asset summary for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ",  required = true,
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/assetsummary", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsAssetSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID", required = true) String assetUUID) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getAssetSummaryApiCounter().increment();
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

                ITAMPSAssetDetailsAssetSummary itampsAssetDetailsAssetSummary = datastoreService.getITAMPSAssetDetailsAssetSummary(customerUUID, assetUUID);

                return GenericRESTResponseHandler.generateResponseJSON(itampsAssetDetailsAssetSummary, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving asset summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving asset summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving asset summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getAssetSummaryApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


    @ApiOperation(value = "Get system information for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsSystemInformation.class,
            notes = "This API operation is used to get system information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ", required = true,
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/systeminformation", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsSystemInformation(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID", required = true) String assetUUID) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getSystemInformationApiCounter().increment();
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

                ITAMPSAssetDetailsSystemInformation itampsAssetDetailsSystemInformation = datastoreService.getITAMPSAssetDetailsSystemInformation(customerUUID, assetUUID);

                return GenericRESTResponseHandler.generateResponseJSON(itampsAssetDetailsSystemInformation, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving system information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving system information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving system information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getSystemInformationApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


    @ApiOperation(value = "Get network information for a given customer, assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsNetworkInformation.class,
            notes = "This API operation is used to get network information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ", required = true,
                    dataType = "String", paramType = "query")
    })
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
                log.error("Error while retrieving network information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving network information.", exception);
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


    @ApiOperation(value = "Get open ports information for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsOpenPorts.class,
            notes = "This API operation is used to get open ports for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on open port attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageNumber", value = "Page Number, start from zero e.g. 2",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "pageSize", value = "Limit number of rows to be returned per page, default is -1  e.g. 50",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"openPorts.port\":\"asc\"}]",
                    dataType = "String", paramType = "query")

    })
    @RequestMapping(value = "/itampsassetdetails/openports", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsOpenPorts(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "assetUUID") String assetUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getOpenPortsApiCounter().increment();

        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

            try {
                if (pageNumber == null) {
                    pageNumber = 0;
                }
                pageNumber = pageNumber.intValue();

                if (pageSize == null)
                    pageSize = 10;
                pageSize = pageSize.intValue();

                ITAMPSAssetDetailsOpenPorts itampsAssetDetailsOpenPorts = datastoreService.getITAMPSAssetDetailsOpenPorts(customerUUID, filter, assetUUID, sort, pageNumber.intValue(), pageSize.intValue());

                long totalCount = itampsAssetDetailsOpenPorts.getTotalCount();

                if (totalCount == 0) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching open Ports found.", HttpStatus.NOT_FOUND);
                }
                MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();
                List<String> valueList = new ArrayList<>();
                valueList.add(totalCount + "");
                headers.put(COUNT, valueList);

                return GenericRESTResponseHandler.generateResponseJSON(itampsAssetDetailsOpenPorts, headers, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving open ports information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving open ports information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving open ports information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getOpenPortsApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }



    @ApiOperation(value = "Get traffic information for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),

            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "dateField", value = "Traffic field over which traffic data distribution will be calculated.",
                    dataType = "String", paramType = "query", defaultValue = DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD),
            @ApiImplicitParam(
                    name = "groupBy", value = "Traffic data distribution attributes ", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "interval", value = "Traffic data distribution interval ",
                    dataType = "String", paramType = "query", defaultValue = DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")
    })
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
        monitoringConfig.getTrafficVolumeApiCounter().increment(String.valueOf(groupByList));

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
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficVolumeApiTagTimer().record(String.valueOf(groupByList), processingTime);
        }
    }


    @ApiOperation(value = "Get traffic information for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")
    })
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
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getTrafficTableApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }

    @ApiOperation(value = "Get traffic information for a given customer and assetUUID.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan assetUUID scanned ",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "groupBy", value = "Traffic data distribution attributes, we can do group by upon rxBytes and txBytes both or either of one for ex: rxBytes,txBytes or rxBytes or txBytes", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startDate", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")

    })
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
                log.error("Error while retrieving traffic summary information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving traffic summary information.", exception);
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


    @ApiOperation(value = "Get passive scanner information for a given customer and leAssetId.", produces = "application/json", response = Set.class,
            notes = "This API operation is used to get passive scanner the asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "assetUUID", value = "Passive Scan Asset Id scanned by a specific LE", required = true,
                    dataType = "String", paramType = "query")
    })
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
                String errorMsg = "Failed to validate leAssetId. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

            try {
                List<PassiveScannerListResponseEntry> passiveScannerListResponseEntries = datastoreService.getAssetScannerDetails(customerUUID, assetUUID);
                if (CollectionUtils.isNullOrEmpty(passiveScannerListResponseEntries)) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching passive scanners found for the asset.", HttpStatus.NOT_FOUND);
                }
                return GenericRESTResponseHandler.generateResponseJSON(passiveScannerListResponseEntries, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving passive scanner information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving passive scanner information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving passive scanner information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getPassiveScannerApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


    @RequestMapping(value = "/itampsassetdetails/assetdetails", method = RequestMethod.GET)
    public ResponseEntity getAssetDetailsForTrafficSummary(
            @RequestHeader(name = "customerUUD") String customerUUID,
            @RequestHeader(name = "assetUUD") String assetUUID ){

        AssetDetailsForTrafficSummaryResponse assetDetailsForTrafficSummaryResponse = new AssetDetailsForTrafficSummaryResponse();
        long processingStartTime = System.nanoTime();
        monitoringConfig.getAssetDetailsApiCounter().increment();
        try{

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
                String errorMsg = "Failed to validate leAssetId. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

                assetDetailsForTrafficSummaryResponse = datastoreService.getAssetDetailsForTrafficSummary(customerUUID,assetUUID);

        }catch (Exception e){
            log.error("Error occurred while fetching the asset details for customer [{}] and asset [{}] ",customerUUID,assetUUID,e);

        }finally {
            long processingTime = System.nanoTime() - processingStartTime;
            monitoringConfig.getAssetDetailsApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }


        return GenericRESTResponseHandler.generateResponseJSON(assetDetailsForTrafficSummaryResponse,false);

    }

    /*@ApiOperation(value = "Get customerUUID from ES and then fetch details from Cassandra for those assets then write on topic", produces = "application/json", response = Set.class,
            notes = "This API operation is used to get assetUUID and then fetch details for those assets and publish to kafka topic for ITAM PS data migration to GRC ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "List<String>", paramType = "header")
    })*/

    @RequestMapping(value = "/initiatemigrationtogrc", method = RequestMethod.GET)
    public ResponseEntity initiateMigrationForGRC(@RequestHeader("customerUUIDs") List<String> customerUUIDs){

        try{
            int startPage = 0;
            int pageLimit = esConfig.getEsQueryScrollSize();
            log.info("Customer Migration api is invoked with threadCount [{}], openPortThreshold [{}]" +
                    ", interfaceThreshold [{}], failureThreshold [{}], cassBAtchSize [{}] migraionStatusTtl [{}] ",
                    esConfig.getCustomerMigrationThreadCount(),esConfig.getOpenPortThreshold(), esConfig.getInterfacesThreshold(),
                    esConfig.getFailurePercentThreshold(), esConfig.getCassBatchSize(),esConfig.getCustomerMigrationStatusTtl());
            for( String customerUUID : customerUUIDs) {
                log.info("Customer migration started for the customer [{}] ", customerUUID);
                Instant currTime = Instant.now();
                ITAMPSAssetSearchResponse itampsAssetSearchResponse = datastoreService.initiateMigrationOfAssetsToGRC(customerUUID, null, null, startPage, pageLimit, null, esConfig.getStartDate(), esConfig.getEndDate());
                Instant currSecTime = Instant.now();
                long timeElapsed = Duration.between(currTime,currSecTime).toMillis();
                log.info("Time taken to migrate customer [{}] is [{}]",customerUUID,timeElapsed+ " ms");
                if(itampsAssetSearchResponse != null) {
                    log.debug("Details for customerUUID is [{}] and asset count is ", itampsAssetSearchResponse, itampsAssetSearchResponse.getTotalCount());
                }
            }

        }catch (Exception e){
            MigrationResponse migrationResponse = new MigrationResponse();
            log.error("Error occurred while migrating ITAM PS data to GRC ", e);
            migrationResponse.setResponse("Migration Failed due to internal error ");
            return GenericRESTResponseHandler.generateResponseJSON(migrationResponse,false);
        }

        return new ResponseEntity("Migration is successful", HttpStatus.OK);
    }

    @RequestMapping(value = "/fetchmigrationstatus", method = RequestMethod.GET)
    public ResponseEntity getMigrationStatus(@RequestHeader("customerUUID") String customerUUID){
        MigrationResponse migrationResponse = new MigrationResponse();
        try {
            String status = datastoreService.fetchMigrationStatusFromCache(customerUUID);
            if (status == null || status.equalsIgnoreCase("")) {
                migrationResponse.setResponse(MigrationStatusEnum.NOT_STARTED.name());
            } else {
                migrationResponse.setResponse(status);
            }
        }catch (Exception e){
            return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(),HttpStatus.BAD_REQUEST);
        }

        return GenericRESTResponseHandler.generateResponseJSON(migrationResponse,false);
    }


    @ApiOperation(value = "Customer specific migration status update api ", produces = "application/json", response = Set.class,
            notes = "This API operation is used to update the customer migration to grc status")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "status", value = "status value would be FAILED,IN_PROGRESS,COMPLETED,NOT_STARTED ", required = true,
                    dataType = "String", paramType = "header")
    })

    @RequestMapping(value = "/updatemigrationstatus", method = RequestMethod.PUT)
    public ResponseEntity updateMigrationStatus(@RequestHeader("customerUUID") String customerUUID,
                                                @RequestHeader("status") String status){

        String result = datastoreService.updateMigrationStatus(customerUUID, status);
        if( result.equalsIgnoreCase("Failed")) {
            return new ResponseEntity("Failed to update the migration status", HttpStatus.BAD_REQUEST);
        }else {
            return new ResponseEntity("Migration status updated successfully", HttpStatus.OK);
        }

    }

}
