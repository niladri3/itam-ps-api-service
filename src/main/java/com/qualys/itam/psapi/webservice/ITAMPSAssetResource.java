package com.qualys.itam.psapi.webservice;

import com.codahale.metrics.Timer;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.exception.PlatformException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.Cassandra.*;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.model.elasticsearch.ScannerInfo;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.ITAMGrpByResponse;
import com.qualys.itam.psapi.response.ITAMPSAssetSearchResponse;
import com.qualys.itam.psapi.service.DatastoreService;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;




@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})
@Api(value = "APIs to get the ITAM Passive Scan Asset data (OS and Hardware) based on the filter", description = "APIs to get ITAM Passive Scan Asset data (OS and Hardware) based on the filter data", produces = "application/json", consumes = "application/json")
@Slf4j
public class ITAMPSAssetResource {

    private static final String DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL = "5m";
    private static final String DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD = "timestamp";
    @Autowired
    private DatastoreService datastoreService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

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
                    name = "startDate", value = "Start Date",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endDate", value = "End Date",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassets", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetData(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate) {

        Timer.Context context = null;
        try {
            context = monitoringConfig.getAssetDataTimer().time();
            monitoringConfig.getAssetDataMeter().mark();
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
                ITAMPSAssetSearchResponse ITAMPSAssetSearchResponse = datastoreService.paginationSearch(customerUUID, filter, startPage, pageLimit, sort, startDate, endDate);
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
            context.stop();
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
                    name = "filter", value = "Filter criteria to list assets",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "groupBy", value = "Comma separated list of groupBy parameters",
                    dataType = "List<String>", paramType = "query"),
            @ApiImplicitParam(
                    name = "limit", value = "Limit number of rows to be returned e.g. 5",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"dateTime\":\"asc\"}]",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "interval", value = "GroupBy interval for date fields. Valid values are y(year), q(quarter), M(month), w(week), d(day), h(hour), m(minute), s(second) e.g. 1d",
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
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "groupBy", required = false) List<String> groupBy,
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

        Timer.Context context = monitoringConfig.getAssetCountAPITimer().time();
        monitoringConfig.getAssetCountAPIMeter().mark();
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

                Map<String, Long> result_Map;
                ElasticResult elasticResult = datastoreService.countQuery(customerUUID, filter, groupBy, limit, sort, interval, startDate, endDate, pageNumber.longValue(), pageSize.longValue());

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
                log.error("Error while counting passive scan assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while counting passive scan assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while counting passive scan assets.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            context.stop();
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
                    name = "groupByToken", value = "asset field on which to apply group-by", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Filter criteria to list assets",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "limit", value = "Limit number of rows to be returned e.g. 5",
                    dataType = "Number", paramType = "query"),
            @ApiImplicitParam(
                    name = "sort", value = "Sorting fields in JSON format e.g. [{\"dateTime\":\"asc\"}]",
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

        Timer.Context context = monitoringConfig.getAssetGroupByTimer().time();
        monitoringConfig.getAssetGroupByMeter().mark();
        try {
            ITAMGrpByResponse itamGrpByResponse = datastoreService.groupByAssetInfo(customerUUID, groupByToken, filter, limit, sort, startDate, endDate, pageNumber.longValue(), pageSize.longValue());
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
            context.stop();
        }
    }


    @ApiOperation(value = "API to allow aggregating assets on two levels for a given customer and search criteria ", produces = "application/json", response = ITAMPSAssetSearchResult.class,
            notes = "This API operation is used to aggregate asset data by two attributes for given customer after applying given filter. " +
                    "User can specify starting page number and page size. Response data will be sorted on sort field.")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "filter", value = "Filter criteria to aggregate assets or softwares e.g. netbiosName: 'acme' AND name: 'acme.qualys.com'",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "groupByToken", value = "An ordered list of group by tokens.",
                    dataType = "List", paramType = "query"),

            @ApiImplicitParam(
                    name = "limit", value = "No. of results to be returned.",
                    dataType = "Number", paramType = "query"),

    })
    @RequestMapping(value = "/itampsassets/multiLevelGrpBy", method = RequestMethod.GET)
    public ResponseEntity subGrpBy(@RequestHeader(name = "customerUUID") String customerUUID,
                                   @RequestParam(name = "filter", required = false) String filter,
                                   @RequestParam(name = "groupByToken", required = true) List<String> groupByToken,
                                   @RequestParam(name = "needNestedCounts") boolean needNested,
                                   @RequestParam(name = "limit", required = false) Number limit) {

        if (limit == null) {
            log.debug("Limit param not provided. Using default limit value : [{}]", 5);
            limit = 5;
        }
        return GenericRESTResponseHandler.generateResponseJSON(datastoreService.subGrpBy(customerUUID, filter, groupByToken, needNested, limit), false);
    }


    @ApiOperation(value = "Get asset summary for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsAssetSummary.class,
            notes = "This API operation is used to get asset summary for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leId", value = "The Id of the Lan Enforcer Appliance",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/assetsummary", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsAssetSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leId", required = true) String leId,
            @RequestParam(name = "leAssetId", required = true) String leAssetId) {

        Timer.Context context = monitoringConfig.getAssetSummaryAPITimer().time();
        monitoringConfig.getAssetSummaryAPIMeter().mark();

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

                ITAMPSAssetDetailsAssetSummary itampsAssetDetailsAssetSummary = datastoreService.getITAMPSAssetDetailsAssetSummary(customerUUID, leId, leAssetId);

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
            context.stop();
        }
    }


    @ApiOperation(value = "Get system information for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsSystemInformation.class,
            notes = "This API operation is used to get system information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leId", value = "The Id of the Lan Enforcer Appliance",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/systeminformation", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsSystemInformation(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leId", required = true) String leId,
            @RequestParam(name = "leAssetId", required = true) String leAssetId) {

        Timer.Context context = monitoringConfig.getAssetSystemInfoTimer().time();
        monitoringConfig.getAssetSystemInfoAPIMeter().mark();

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

                ITAMPSAssetDetailsSystemInformation itampsAssetDetailsSystemInformation = datastoreService.getITAMPSAssetDetailsSystemInformation(customerUUID, leId, leAssetId);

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
            context.stop();
        }
    }


    @ApiOperation(value = "Get network information for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsNetworkInformation.class,
            notes = "This API operation is used to get network information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leId", value = "The Id of the Lan Enforcer Appliance",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/networkinformation", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsNetworkInformation(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leId", required = true) String leId,
            @RequestParam(name = "leAssetId", required = true) String leAssetId) {

        Timer.Context context = monitoringConfig.getAssetNetworkInfoTimer().time();
        monitoringConfig.getAssetNetworkInfoAPIMeter().mark();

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

                ITAMPSAssetDetailsNetworkInformation itampsAssetDetailsNetworkInformation = datastoreService.getITAMPSAssetDetailsNetworkInformation(customerUUID, leId, leAssetId);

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
            context.stop();
        }
    }


    @ApiOperation(value = "Get open ports information for a given customer and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsOpenPorts.class,
            notes = "This API operation is used to get open ports for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on open port attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/openports", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsOpenPorts(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leAssetId") String leAssetId,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort) {

        Timer.Context context = monitoringConfig.getAssetOpenPortsAPITimer().time();
        monitoringConfig.getAssetOpenPortsAPIMeter().mark();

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

                ITAMPSAssetDetailsOpenPorts itampsAssetDetailsOpenPorts = datastoreService.getITAMPSAssetDetailsOpenPorts(customerUUID, filter, leAssetId, sort, pageNumber.intValue(), pageSize.intValue());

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
            context.stop();
        }
    }



    @ApiOperation(value = "Get traffic information for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),

            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "dateField", value = "Traffic field over which traffic data distribution will be calculated.",
                    dataType = "String", paramType = "query", defaultValue = DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD),
            @ApiImplicitParam(
                    name = "groupBy", value = "Traffic data distribution attributes ", required = true,
                    dataType = "List<String>", paramType = "query"),
            @ApiImplicitParam(
                    name = "interval", value = "Traffic data distribution interval ",
                    dataType = "String", paramType = "query", defaultValue = DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL),
            @ApiImplicitParam(
                    name = "startTS", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endTS", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/trafficvolume", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsTrafficSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leAssetId") String leAssetId,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "dateField", required = false) String dateField,
            @RequestParam(name = "groupBy") List<String> groupByList,
            @RequestParam(name = "interval", required = false) String interval,
            @RequestParam(name = "startTS") String startTS,
            @RequestParam(name = "endTS") String endTs) {

        Timer.Context context = monitoringConfig.getAssetTrafficVolumeAPITimer().time();
        monitoringConfig.getAssetTrafficVolumeAPIMeter().mark();

        try {

            try {

                if (StringUtils.isEmpty(interval)) {
                    interval = DEFAULT_TRAFFIC_HISTOGRAM_INTERVAL;
                }
                if (StringUtils.isEmpty(dateField)) {
                    dateField = DEFAULT_TRAFFIC_HISTOGRAM_DATE_FIELD;
                }
                Map<String, List<List>> trafficVolume = datastoreService.getITAMPSAssetDetailsTrafficVolume(customerUUID, leAssetId, filter, dateField, groupByList, interval, startTS, endTs);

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
            context.stop();
        }
    }


    @ApiOperation(value = "Get traffic information for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE", required = true,
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "startTS", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endTS", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/traffictable", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsTrafficTable(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leAssetId") String leAssetId,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "startTS", required = false) String startTS,
            @RequestParam(name = "endTS", required = false) String endTs) {

        Timer.Context context = monitoringConfig.getAssetTrafficTableAPITimer().time();
        monitoringConfig.getAssetTrafficTableAPIMeter().mark();

        try {

            try {

                List<GenericGroupByIdResponseEntry> groupByIdResponseEntries = datastoreService.trafficTable(customerUUID, leAssetId, filter, startTS, endTs);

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
            context.stop();
        }
    }

    @ApiOperation(value = "Get traffic information for a given customer, leId and leAssetId.", produces = "application/json", response = ITAMPSAssetDetailsTrafficSummary.class,
            notes = "This API operation is used to get traffic information for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "filter", value = "Search filter on traffic attributes.",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "groupBy", value = "Traffic data distribution attributes ", required = true,
                    dataType = "List<String>", paramType = "query"),
            @ApiImplicitParam(
                    name = "startTS", value = "Starting timestamp in the range over which traffic distribution will be calculated.",
                    required = true, dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "endTS", value = "Ending timestamp in the range over which traffic distribution will be calculated. ",
                    required = true, dataType = "String", paramType = "query")

    })
    @RequestMapping(value = "/itampsassetdetails/aggs", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetAggregatedValues(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leAssetId") String leAssetId,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "groupBy", required = false) List<String> groupBy,
            @RequestParam(name = "startTS", required = false) String startTS,
            @RequestParam(name = "endTS", required = false) String endTs) {

        try {

            try {

                ElasticResult elasticResult = datastoreService.countQueryForDiffAggTypes(customerUUID, leAssetId, filter, groupBy, startTS, endTs);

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
            //context.stop();
        }
    }


    @ApiOperation(value = "Get destination ports services information for a given customer, leId, leAssetId and timestamp.", produces = "application/json", response = TrafficSummaryDestPortServicesInfo.class,
            notes = "This API operation is used to get destination ports services information at a specific timestamp for a passive scanned asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leId", value = "The Id of the Lan Enforcer Appliance",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE",
                    dataType = "String", paramType = "query"),
            @ApiImplicitParam(
                    name = "timestamp", value = "timestamp",
                    dataType = "Long", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/destportservicestrafficinfo", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMPSAssetDetailsDestPortServicesTrafficInfo(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leId", required = true) String leId,
            @RequestParam(name = "leAssetId", required = true) String leAssetId,
            @RequestParam(name = "timestamp", required = true) Long timestamp) {


        try {

            try {

                TrafficSummaryDestPortServicesInfo trafficSummaryDestPortServicesInfo = datastoreService.getITAMPSAssetDetailsDestPortServicesTrafficInfo(customerUUID, leId, leAssetId, timestamp);

                return GenericRESTResponseHandler.generateResponseJSON(trafficSummaryDestPortServicesInfo, false);
            } catch (ServiceException exception) {
                log.error("Error while retrieving destination port services traffic information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (PlatformException exception) {
                log.error("Error while retrieving destination port services traffic information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            } catch (Exception exception) {
                log.error("Error while retrieving destination port services traffic information.", exception);
                return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } finally {
            //context.stop();
        }
    }

    @ApiOperation(value = "Get passive scanner information for a given customer and leAssetId.", produces = "application/json", response = Set.class,
            notes = "This API operation is used to get passive scanner the asset. ")
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "customerUUID", value = "Customer UUID", required = true,
                    dataType = "String", paramType = "header"),
            @ApiImplicitParam(
                    name = "leAssetId", value = "Passive Scan Asset Id scanned by a specific LE", required = true,
                    dataType = "String", paramType = "query")
    })
    @RequestMapping(value = "/itampsassetdetails/passivescanners", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getAssetScannerSummary(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "leAssetId") String leAssetId,
            @RequestParam(name = "sort", required = false) String sort) {

        Timer.Context context = monitoringConfig.getAssetScannerInfoAPITimer().time();
        monitoringConfig.getAssetScannerInfoAPIMeter().mark();

        try {

            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
            try {
                SanityValidator.validateUUIDString(leAssetId);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate leAssetId. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(e.getMessage(), HttpStatus.BAD_REQUEST);
            }

            try {
                Map<ScannerInfo, List<ScannerInfo>> scanners = datastoreService.getAssetScannerDetails(customerUUID, leAssetId);
                return GenericRESTResponseHandler.generateResponseJSON(scanners, false);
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
            context.stop();
        }
    }

}
