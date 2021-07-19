package com.qualys.itam.psapi.webservice;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.response.asset.details.AssetDetailsResponse;
import com.qualys.itam.psapi.service.asset.details.AssetDetailsService;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/", produces = {"application/json", "application/vnd.qualys.itam.psapi.v2.0+json"})
@Api(value = "Get all attributes of assets",description = "This is the API to get all the attributes for an assets. This is getting used internally to debug issues",produces = "application/json", consumes = "application/json")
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
    @RequestMapping(value = "/getattributesofassets", method = RequestMethod.GET)
    public ResponseEntity getAssetAttributes(@RequestHeader("customerUUID") String customerUUID,
                                                 @RequestHeader("assetUUID") String assetUUID) throws Exception {

        AssetDetailsResponse assetDetailsResponse = new AssetDetailsResponse();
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
}
