package com.qualys.itam.psapi.webservice;

import com.qualys.itam.psapi.response.asset.details.AssetDetailsResponse;
import com.qualys.itam.psapi.service.asset.details.AssetDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v2.0+json"})
@Slf4j
public class AssetDetailsResource {

    @Autowired
    private AssetDetailsService assetDetailsService;

    /**
     * This is the API to expose asset attributes for debugging the customer issue
     * Requested by PS team
     * @param customerUUID
     * @param assetUUID
     * @return
     */
    @Operation(summary = "Api to get all useful asset data")
    @RequestMapping(value = "/getattributesofassets", method = RequestMethod.GET)
    public ResponseEntity getAssetAttributes(@RequestHeader("customerUUID") String customerUUID,
                                                 @RequestHeader("assetUUID") String assetUUID) throws Exception {

        AssetDetailsResponse assetDetailsResponse = new AssetDetailsResponse();

        // Throw a dummy error to track error loggers

        catchDummyException();

        catchDummyExceptionWithoutStackTrace();

        try {
             assetDetailsResponse = assetDetailsService.getAssetAttributes(customerUUID, assetUUID);
        }catch (Exception e){
            throw e;
        }
        if(assetDetailsResponse == null){
            return new ResponseEntity("No asset Fond", HttpStatus.NOT_FOUND);
        }else {
            return new ResponseEntity(assetDetailsResponse, HttpStatus.OK);
        }
    }

    public void catchDummyException() {

        log.info("Catching dummy runtime exception");
        try {
            throwException();
        } catch(Exception e) {
            log.error("Dummy exception caught, error message : {} , stackTrace : {}.", e.getMessage(), e.getStackTrace());
        }

    }

    public void catchDummyExceptionWithoutStackTrace() {

        log.info("Catching dummy runtime exception again");
        try {
            throwException();
        } catch(Exception e) {
            log.error("Dummy exception caught, error message : {}, exception : ", e.getMessage(), e);
        }

    }

    public void throwException() {
        throw new RuntimeException("Test Runtime Exception");
    }
    
}
