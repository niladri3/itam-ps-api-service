package com.qualys.itam.psapi.service.agms.impl;

import com.qualys.itam.psapi.config.ActivateAssetConfig;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.response.agms.AddIPResponse;
import com.qualys.itam.psapi.response.agms.AssetGroupResponse;
import com.qualys.itam.psapi.response.agms.ModuleIPCountResponse;
import com.qualys.itam.psapi.response.agms.NetworkResponse;
import com.qualys.itam.psapi.service.agms.AGMSHelperService;
import lombok.extern.slf4j.Slf4j;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Future;

import static com.qualys.itam.psapi.util.ITAMApiServiceErrorCode.*;

@Service
@Slf4j
public class AGMSHelperServiceImpl implements AGMSHelperService {

    RestTemplate restTemplate;
    ActivateAssetConfig activateAssetConfig;
    public AGMSHelperServiceImpl(@Autowired RestTemplate restTemplate,@Autowired ActivateAssetConfig activateAssetConfig){
        this.restTemplate=restTemplate;
        this.activateAssetConfig=activateAssetConfig;
    }
    @Override
    public NetworkResponse getNetworksForUsers(Long subscriptionId, Long userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
        headers.add("Accept", MediaType.APPLICATION_JSON.toString());
        String endPoint=activateAssetConfig.getAgmsBaseUrl()+ActivateAssetConfig.NETWORK_LIST_API;
        ResponseEntity<NetworkResponse> responseEntity=null;
        JSONObject jsonObject =new JSONObject();
        jsonObject.put("subscriptionId", subscriptionId);
        jsonObject.put("userId", userId);
        jsonObject.put("offset",0);
        jsonObject.put("sortByColumn","name");
        jsonObject.put("sortOrder","asc");
        jsonObject.put("limit",activateAssetConfig.getNetworkListLimit());
        HttpEntity httpEntity = new HttpEntity(jsonObject,headers);
        try {
            responseEntity = restTemplate.exchange(endPoint, HttpMethod.POST, httpEntity, NetworkResponse.class);
            if (responseEntity!=null && responseEntity.getStatusCode() == HttpStatus.OK) {
                log.info("Successfully fetched network list for subscriptionId:[{}],userId:[{}]",subscriptionId,userId);
            } else {
                log.error("Error while calling network list api for subscriptionId:[{}], userId:[{}] ",
                        subscriptionId,userId,responseEntity!=null?responseEntity.getStatusCode():responseEntity);
                throw new ServiceException(FAILED_TO_EXECUTE_AGMS_USER_NETWORK_LIST_API,
                        "Error while calling network list api for subscriptionId, userId",
                        subscriptionId,userId,responseEntity!=null
                        ?responseEntity.getStatusCode().toString():"");
            }
        }catch (RestClientException e){
            log.error("Error while calling network list api for subscriptionId:[{}], userId:[{}]",subscriptionId,userId,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_USER_NETWORK_LIST_API,
                    "Error while calling network list api for subscriptionId, userId",
                    subscriptionId,userId,e.getMessage());
        }
        return responseEntity.getBody();
    }

    @Override
    public List<AssetGroupResponse> getAssignedAssetGroups(Long subscriptionId, Long userId, Long networkId) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
        headers.add("Accept", MediaType.APPLICATION_JSON.toString());
        String endPoint=activateAssetConfig.getAgmsBaseUrl()+ActivateAssetConfig.AG_LIST_API;
        ResponseEntity<List<AssetGroupResponse>> responseEntity=null;
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromHttpUrl(endPoint)
        .queryParam("subscriptionId", subscriptionId)
        .queryParam("userId", userId)
        .queryParam("entityUserId",userId)
        .queryParam("networkId",networkId)
        .queryParam("param","ADD_IP");
        HttpEntity httpEntity = new HttpEntity(headers);
        try {
            responseEntity = restTemplate.exchange(uriBuilder.toUriString(), HttpMethod.GET, httpEntity, new ParameterizedTypeReference<List<AssetGroupResponse>>(){});
            if (responseEntity!=null && responseEntity.getStatusCode() == HttpStatus.OK) {
                log.info("Successfully fetched asset groups for subscriptionId:[{}],userId:[{}], networkId:[{}]",
                        subscriptionId,userId,networkId);
            } else {
                log.error("Error while calling asset groups API for subscriptionId:[{}], userId:[{}],networkId:[{}] ",
                        subscriptionId,userId,networkId,
                        responseEntity!=null?responseEntity.getStatusCode():responseEntity);
                throw new ServiceException(FAILED_TO_EXECUTE_AGMS_USER_AG_API,
                        "Error while calling asset group api for subscriptionId:[{}], userId:[{}]: {}",
                        subscriptionId,userId,responseEntity!=null?responseEntity.getStatusCode():responseEntity);
            }
        }catch (RestClientException e){
            log.error("Error while calling asset group api for subscriptionId:[{}], userId:[{}],networkid:[{}]",
                    subscriptionId,userId,networkId,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_USER_AG_API,
                    "Error while calling asset group api for subscriptionId:[{}], userId:[{}]: {}",
                    subscriptionId,userId,e.getMessage());
        }
        return responseEntity.getBody();
    }

    @Override
    @Async("fetchModuleWiseIPCount")
    public Future<List<ModuleIPCountResponse.Response>> getAssetIPCount(Long subscriptionId, Long userId, Set<String> modules) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
        headers.add("Accept", MediaType.APPLICATION_JSON.toString());
        String endPoint=activateAssetConfig.getAgmsBaseUrl()+ActivateAssetConfig.IP_COUNT_INFO;
        ResponseEntity<ModuleIPCountResponse> responseEntity=null;
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromHttpUrl(endPoint)
                .queryParam("subscriptionId", subscriptionId)
                .queryParam("userId", userId)
                .queryParam("moduleName",modules)
                .queryParam("requestId", UUID.randomUUID().toString())
                .encode();

        HttpEntity httpEntity = new HttpEntity(headers);
        try {
            responseEntity = restTemplate.exchange(uriBuilder.toUriString(), HttpMethod.GET, httpEntity,ModuleIPCountResponse.class);
            if (responseEntity!=null && responseEntity.getStatusCode() == HttpStatus.OK) {
                log.info("Successfully fetched asset ip count for subscriptionId:[{}],userId:[{}],module:[{}]",
                        subscriptionId,userId,modules);
            } else {
                log.error("Error while calling asset ip count for subscriptionId:[{}],userId:[{}],module:[{}]",
                        subscriptionId,userId,modules,
                        responseEntity!=null?responseEntity.getStatusCode():responseEntity);
                throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                        "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                        subscriptionId,userId,responseEntity!=null?responseEntity.getStatusCode():responseEntity);
            }
        }catch (RestClientException e){
            log.error("Error while calling asset ip count for subscriptionId:[{}],userId:[{}]",
                    subscriptionId,userId,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling asset group api for subscriptionId:{}, userId:{}: {}",
                    subscriptionId,userId,e.getMessage());
        }
        return new AsyncResult(responseEntity.getBody().getCountResponseList());
    }

    @Override
    public AddIPResponse addIp(Long subscriptionId, Long userId, String userRole,Long networkId, Long assetGroupId,
                                String ips, List<String> modules, List<String> trackingMethods) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
        headers.add("Accept", MediaType.APPLICATION_JSON.toString());
        String endPoint=activateAssetConfig.getAgmsBaseUrl()+ActivateAssetConfig.ADD_IP_API;
        ResponseEntity<AddIPResponse> responseEntity=null;
        JSONObject jsonObject =new JSONObject();
        jsonObject.put("subscriptionId", subscriptionId);
        jsonObject.put("userId", userId);
        jsonObject.put("networkId", networkId);
        if(!ActivateAssetConfig.MANAGER_ROLE.equalsIgnoreCase(userRole))
            jsonObject.put("assetGroupId", assetGroupId);
        jsonObject.put("ips",ips);
        jsonObject.put("modules",modules);
        jsonObject.put("trackingTypes",trackingMethods);
        jsonObject.put("requestId", UUID.randomUUID().toString());

        HttpEntity httpEntity = new HttpEntity(jsonObject,headers);

        try {
            responseEntity = restTemplate.exchange(endPoint, HttpMethod.POST,
                    httpEntity,AddIPResponse.class);
            if (responseEntity!=null && responseEntity.getStatusCode() == HttpStatus.OK
                || responseEntity.getStatusCode()==HttpStatus.ACCEPTED) {
                log.info("Successfully added IPs for subscriptionId:[{}],userId:[{}] to modules:[{}]." +
                                "Response is: [{}] ",
                        subscriptionId,userId,modules,responseEntity.getBody());
            } else {
                log.error("Error while calling add IPs to Module API for subscriptionId:[{}],userId:[{}]",
                        subscriptionId,userId,
                        responseEntity!=null?responseEntity.getStatusCode():responseEntity);
                throw new ServiceException(FAILED_TO_EXECUTE_AGMS_ADD_IP_API,
                        "Error while calling add IPs to Module API for subscriptionId:{}, userId:{}: {}",
                        subscriptionId,userId,responseEntity!=null?responseEntity.getStatusCode()
                        :responseEntity);
            }
        }catch (RestClientException e){
            log.error("Error while calling add IPs to Module API for subscriptionId:[{}],userId:[{}]",
                    subscriptionId,userId,e);
            throw new ServiceException(FAILED_TO_EXECUTE_AGMS_IP_COUNT_API,
                    "Error while calling add IPs to Module API for subscriptionId:{}, userId:{}: {}",
                    subscriptionId,userId,e.getMessage());
        }
        return responseEntity.getBody();
    }
}
