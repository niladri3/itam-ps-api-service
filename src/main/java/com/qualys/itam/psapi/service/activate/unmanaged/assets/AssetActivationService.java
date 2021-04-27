package com.qualys.itam.psapi.service.activate.unmanaged.assets;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetActivationDetails;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.AssetGroup;
import com.qualys.itam.psapi.response.activate.unmanaged.assets.Network;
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
    AssetActivationDetails getAssetActivationDetails(String customerUUID, String assetUUID,
                                                int subscriptionId, int userId,String userRole,
                                                     List<String> assignedModules);
    /*
    * This methods fetches all available networks for an user by calling AGMS
    *  /user/networklist API.
    * */
    List<Network> getNetworksForUsers(int subscriptionId, int userId);
    /*
    * This methods fetches assigned asset groups to an user by calling AGMS's
    * /user/assetgroup get API.
    *
    * */
    List<AssetGroup> getAssignedAssetGroups(int subscriptionId, int userId,String userRole,
                                            int networkId);
    /*
     * This methods reads asset related data from DB required for populating activation of unmanaged
     * asset form. for,eg, Ips,sensor name,etc.
     *
     * */
    AssetDetails getAssetSpecificDetailsForActivation(String customerUUID,String assetUUID)
            throws ITAMDatabaseException;
    /*
    * This methods fetches available IP Count for a module my calling AGMS's
    * /asset/ipCountInfo API
    * */
    List<ModuleIPCountResponse.Response> getIPCountForModule(int subscriptionId, int userId, Set<String> module);
    /*
    * This methods calls ADD IP to Module API from AGMS
    *
    * */
    AddIPResponse addIPsToModules(String customerUUID, String assetUUID,
                                  int subscriptionId, int userId, String userRole,
                                  int networkId, int assetGroupId,
                                  String ips, List<String> modules, List<String> trackingMethods);
}
