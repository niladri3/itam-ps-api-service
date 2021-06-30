package com.qualys.itam.psapi.service.agms;

import com.qualys.itam.psapi.response.agms.AddIPResponse;
import com.qualys.itam.psapi.response.agms.AssetGroupResponse;
import com.qualys.itam.psapi.response.agms.ModuleIPCountResponse;
import com.qualys.itam.psapi.response.agms.NetworkResponse;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Future;

/*
* @author: sbihade
* 04/15/2021
*
* */
public interface AGMSHelperService {
    /*
     * This methods fetches all available networks for an user by calling AGMS
     *  /user/networklist API.
     * */
    NetworkResponse getNetworksForUsers(Long subscriptionId, Long userId);
    /*
     * This methods fetches assigned asset groups to an user by calling AGMS's
     * /user/assetgroup get API.
     *
     * */
    List<AssetGroupResponse> getAssignedAssetGroups(Long subscriptionId, Long userId,
                                                    Long networkId);
    /*
     * This methods fetches ip count for modules by calling AGMS's
     * /asset/ipCountInfo get API.
     *
     * */
    Future<List<ModuleIPCountResponse.Response>> getAssetIPCount(Long subscriptionId, Long userId, Set<String> modules);
    /*
     * This methods add ips to modules using AGMS
     * /asset API.
     *
     * */
    AddIPResponse addIp(Long subscriptionId, Long userId, String userRole,Long networkId, Long assetGroupId,
                        String ips, List<String> modules, List<String> trackingMethods);
}
