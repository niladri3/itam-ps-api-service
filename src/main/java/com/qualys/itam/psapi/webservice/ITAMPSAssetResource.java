package com.qualys.itam.psapi.webservice;

import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
//import com.qualys.itam.psapi.config.ITAMApiMonitoringConfig;
import com.qualys.itam.psapi.exception.PlatformException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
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
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;


@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v1.0+json"})
@Api(value = "APIs to get the ITAM Passive Scan Asset data (OS and Hardware) based on the filter", description = "APIs to get ITAM Passive Scan Asset data (OS and Hardware) based on the filter data", produces = "application/json", consumes = "application/json")
@Slf4j
public class ITAMPSAssetResource {

    @Autowired
    private DatastoreService datastoreService;

    private static final String COUNT = "count";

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
    public ResponseEntity getItamAssetData(
            @RequestHeader(name = "customerUUID") String customerUUID,
            @RequestParam(name = "filter", required = false) String filter,
            @RequestParam(name = "pageNumber", required = false) Number pageNumber,
            @RequestParam(name = "pageSize", required = false) Number pageSize,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate) {

        try {
            // TODO : Validations?
            /*
            try {
                SanityValidator.validateUUIDString(customerUUID);
            } catch (ValidationException e) {
                String errorMsg = "Failed to validate customerUUID. " + e.getMessage();
                log.error(errorMsg, e);
                return GenericRESTResponseHandler.generateErrorResponseJSON(errorMsg, HttpStatus.BAD_REQUEST);
            }
            */
            try {

                int startPage = 0;
                int pageLimit = 10;
                if (pageNumber != null)
                    startPage = pageNumber.intValue();

                if (pageSize != null)
                    pageLimit = pageSize.intValue();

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
            //context.stop();
        }
    }


}
