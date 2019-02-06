package com.qualys.itam.psapi.webservice.cache;

import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.service.cache.CacheService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import static com.qualys.itam.ps.common.schema.PSSchemaConstants.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Created by sbihade on 12/05/2018.
 */
@RestController
@RequestMapping(value = "/cache", produces = {"application/json", "application/vnd.qualys.itam.ps.api.v1.0+json"})
@Api(value = "APIs to get/delete ITAM PS cache values", description = "APIs to get/delete ITAM PS cache values", produces = "application/json", consumes = "application/json")
@Slf4j
public class ITAMCacheResource {

    @Autowired
    private CacheService cacheService;

    @ApiOperation(value = "Cleans all the ITAM PS Cache.", produces = "application/json", response = Void.class,
            notes = "This will clean all the ITAM PS caches. HANDLE with CARE. Pass the api token provided in the header." +
                    "cacheNames should to provided comma separated")
    @RequestMapping(value = "/cleanall", method = RequestMethod.DELETE)
    public @ResponseBody
    ResponseEntity cacheCleanAll(@RequestHeader(name = "cacheNames") String cacheNames,@RequestHeader(name = "authToken") String authToken) {
        ResponseEntity responseEntity;
        try {
            // validate authToken
            if (!PS_CACHE_CLEAN_AUTH_TOKEN.equals(authToken)) {
                // Authentication error cas the CACHE_CLEAN_AUTH_TOKEN is invalid
                log.error("Authentication Error while cleaning ITAM PS caches. INVALID authToken [{}].", authToken);
                return GenericRESTResponseHandler.generateErrorResponseJSON("Authentication Error while cleaning ITAM PS caches. INVALID authToken [" + authToken + "].",
                        HttpStatus.UNAUTHORIZED);
            }
            responseEntity = GenericRESTResponseHandler.generateResponseJSON(cacheService.cleanAll(cacheNames), false);
        } catch (ServiceException exception) {
            log.error("Error while cleaning ITAM caches.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception exception) {
            log.error("Error while cleaning ITAM caches.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }

    @RequestMapping(value = "/getallcount", method = RequestMethod.GET)
    public @ResponseBody
    ResponseEntity cacheGetAllCount() {
        ResponseEntity responseEntity;
        try {
            responseEntity = GenericRESTResponseHandler.generateResponseJSON(cacheService.getAllCount(), false);
        } catch (ServiceException exception) {
            log.error("Error while cleaning ITAM PS caches.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception exception) {
            log.error("Error while cleaning ITAM PS caches.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }
}
