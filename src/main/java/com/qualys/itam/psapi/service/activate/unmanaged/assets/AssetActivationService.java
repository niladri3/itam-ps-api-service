package com.qualys.itam.psapi.service.activate.unmanaged.assets;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.exception.ITAMCassandraException;

import com.qualys.itam.psapi.response.activate.unmanaged.assets.*;
import com.qualys.itam.psapi.response.agms.AddIPResponse;
import com.qualys.itam.psapi.response.agms.ModuleIPCountResponse;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface AssetActivationService {
    /*
    * This method builds response for asset activation get API.
    * Accepts customerUUID,assetUUID,subscriptionId,userId and returns
    * object of AssetActivationDetails
    *
    * */
    AssetActivationDetails getAssetActivationDetails(String customerUUID, List<String> assetUUIDs,
                                                Long subscriptionId, Long userId,String userRole,
                                                     List<String> assignedModules);
    /*
    * This methods fetches all available networks for an user by calling AGMS
    *  /user/networklist API.
    * */
    Set<Network> getNetworksForUsers(Long subscriptionId, Long userId);
    /*
    * This methods fetches assigned asset groups to an user by calling AGMS's
    * /user/assetgroup get API.
    *
    * */
    List<AssetGroup> getAssignedAssetGroups(Long subscriptionId, Long userId,String userRole,
                                            Long networkId);
    /*
     * This methods reads asset related data from DB required for populating activation of unmanaged
     * asset form. for,eg, Ips,sensor name,etc.
     *
     * */
    AssetDetails getAssetSpecificDetailsForActivation(String customerUUID,String assetUUID)
            throws ITAMDatabaseException, ITAMCassandraException;
    /*
    * This methods fetches available IP Count for a module my calling AGMS's
    * /asset/ipCountInfo API
    * */
    List<ModuleIPCountResponse.Response> getIPCountForModule(Long subscriptionId, Long userId, Set<String> module);
    /*
    * This methods calls ADD IP to Module API from AGMS
    *
    * */
    AddIPResponse addIPsToModules(String customerUUID, List<AssetIPWrapper> assetDetailsList,
                                  Long subscriptionId, Long userId, String userRole,
                                  Long networkId, Long assetGroupId,
                                  List<String> modules, List<String> trackingMethods);
}
