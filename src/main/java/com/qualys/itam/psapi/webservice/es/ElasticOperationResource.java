package com.qualys.itam.psapi.webservice.es;

import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.service.es.ElasticSearchCrudService;
import com.qualys.itam.psapi.util.GenericRESTResponseHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Created by sbihade on 19/05/2020.
 */
@RestController
@RequestMapping(value = "/elasticCrud", produces = {"application/json", "application/vnd.qualys.itam.ps.api.v1.0+json"})
@Slf4j
public class ElasticOperationResource {
    @Autowired
    ElasticSearchCrudService elasticSearchCrudService;

    @RequestMapping(value = "/deleteOlderTrafficIndex", method = RequestMethod.GET)
    public @ResponseBody
    ResponseEntity deleteOlderTrafficIndex(@RequestHeader(name = "startingDay") int startingDay,
                                           @RequestHeader(name = "daysToLookBack") int daysToLookBack) {
        ResponseEntity responseEntity;
        try {
            responseEntity = GenericRESTResponseHandler.generateResponseJSON(elasticSearchCrudService.cleanOlderTrafficIndex(startingDay, daysToLookBack), false);
        } catch (ServiceException exception) {
            log.error("Error while deleting traffic indices, Error Message: [{}]", exception.getMessage(), exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception exception) {
            log.error("Error while deleting traffic indices.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }

    @RequestMapping(value = "/trafficIndices", method = RequestMethod.DELETE)
    public @ResponseBody
    ResponseEntity deleteTrafficIndicesOldThan(@RequestHeader(name = "days") int days) {
        ResponseEntity responseEntity;
        try {
            responseEntity = GenericRESTResponseHandler.generateResponseJSON(elasticSearchCrudService.cleanTrafficIndexOlderThan(days), false);
        } catch (ServiceException exception) {
            log.error("Error while deleting traffic indices, Error Message: [{}]", exception.getMessage(), exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception exception) {
            log.error("Error while deleting traffic indices.", exception);
            return GenericRESTResponseHandler.generateErrorResponseJSON(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return responseEntity;
    }
}
