package com.qualys.itam.psapi.webservice.download.asset;


import com.codahale.metrics.Timer;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.PlatformException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.download.DownloadAssetResponse;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.ITAMGrpByResponse;
import com.qualys.itam.psapi.response.download.ITAMPSAssetDownloadResponse;
import com.qualys.itam.psapi.service.DatastoreService;
import com.qualys.itam.psapi.service.download.DownloadPSAssetAPIService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import com.qualys.itam.psapi.util.SanityValidator;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping(value = "/download", produces = {"application/json", "application/vnd.qualys.itam.api.v1.0+json"})
@Slf4j
public class ITAMPSAssetDownloadResource {

    @Autowired
    private DownloadPSAssetAPIService downloadAssetAPIService;

    @Autowired
    private DatastoreService datastoreService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    ElasticSearchService elasticSearchService;

    private static final String COUNT = "count";
    private static final String BUCKET_COUNT = "bucket-count";

    private static final Integer DEFAULT_PAGE_NUMBER = 0;
    private static final Integer DEFAULT_PAGE_SIZE = 5000;

    @Operation(summary = "This api is no longer in use.")
    @RequestMapping(value = "/itamassets/groupByAssetInfo", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getITAMAssetDataWithCountGroupByAssetToken(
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

        monitoringConfig.getDownloadGroupByAssetInfoApiTagCounter().increment(groupByToken);
        long processingStartTime = System.nanoTime();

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
            monitoringConfig.getDownloadGroupByInfoAssetApiTagTimer().record(groupByToken, processingTime);
        }
    }


   @Operation(summary = "This api is no longer in use.")
    @RequestMapping(value = "/itamassets", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity getItamAssetData(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestHeader(name = "userUUID",required = false) String userUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate) {

        long processingStartTime = System.nanoTime();
        monitoringConfig.getDownloadItamPsAssetApiCounter().increment();

        try {
            // TODO : Validations?
            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
            }

            // Logic to make typingConfidence caseInsensitive and introduced unidentified bucket in typingConfidence

            if(filter != null){
                if(filter.contains("typingConfidence")) {
                    filter = elasticSearchService.modifyFiltQryToHandleUnidentifiedBkt( filter );

                }

            }

            try {

                int startPage = DEFAULT_PAGE_NUMBER;
                int pageLimit = DEFAULT_PAGE_SIZE;
                if (pageNumber != null)
                    startPage = pageNumber.intValue();

                if (pageSize != null)
                    pageLimit = pageSize.intValue();

                ITAMPSAssetDownloadResponse downloadResponse = downloadAssetAPIService.paginationSearch(customerUUID,userUUID, filter, startPage, pageLimit, sort, startDate, endDate);
                long totalCount = downloadResponse.getTotalCount();
                List<DownloadAssetResponse> allAssetInfoList = downloadResponse.getAllAssetInfoList();

                if (totalCount == 0) {
                    return GenericRESTResponseHandler.generateErrorResponseJSON("No matching assets found.", HttpStatus.NOT_FOUND);
                }

                MultiValueMap<String, String> header = new LinkedMultiValueMap<>();
                List<String> valueList = new ArrayList<>();
                valueList.add(totalCount + "");
                header.put(COUNT, valueList);

                ResponseEntity responseEntity = GenericRESTResponseHandler.generateResponseJSON(allAssetInfoList, header, false);

                log.debug("ITAM-PS-API_SERVICE Response --> [{}]", responseEntity.toString());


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
            monitoringConfig.getDownloadItamPsAssetApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
        }
    }


}
