package com.qualys.itam.psapi.provider;

import com.qualys.itam.ps.common.cache.caches.CacheConfiguration;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.itam.psapi.exception.RetriableException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.provider.cache.UserTagCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;


/**
 * A Service to provide Scoped tags for a user
 *
 * @author vsharma
 */
@Slf4j
@Component
public class UserTagProvider {

    public static final long NO_TAGS_ASSIGNED_FILTER_NO_ACCESS = -9;


    @Autowired
    UserTagCache userTagCache;

    @Autowired
    ElasticSearchConfig config;

    @Qualifier("apiRetryTemplate")
    @Autowired
    RetryTemplate retryTemplate;

    @Autowired
    CacheConfiguration cacheConfig;

    @Autowired
    RestTemplate restTemplate;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    public String getScopedTags(String customerUuid, String userUuid) {
        String tags = String.valueOf(NO_TAGS_ASSIGNED_FILTER_NO_ACCESS);
        //NO ACCESS IF USER UUID IS NULL
        if (userUuid == null || userUuid.isEmpty())
            return String.valueOf(NO_TAGS_ASSIGNED_FILTER_NO_ACCESS);
        tags = cacheConfig.getRetryTemplate().execute(
                retryContext -> userTagCache.get(userUuid),
                recoveryCallback -> {
                    log.error("Cannot retrieve scoped tags from cache for Customer Uuid : [{}] and user Uuid : [{}]", customerUuid, userUuid, recoveryCallback.getLastThrowable());
                    return null;
                });
        if (StringUtils.isEmpty(tags)) {
            tags = retryTemplate.execute(
                    retryContext -> getScopedTagsFromPortal(customerUuid, userUuid),
                    retryCallback -> {
                        log.error("Exception while fetching for User Scoped Tags for Customer UUID : [{}] , User UUID : [{}] ", customerUuid, userUuid, retryCallback.getLastThrowable());
                        return null;
                    }
            );
            if (userUuid != null && !StringUtils.isEmpty(tags))
                userTagCache.put(userUuid, tags, config.getScopedTagsTtl());
            else {
                //Not putting in cache for NO ACCESS
                tags = String.valueOf(NO_TAGS_ASSIGNED_FILTER_NO_ACCESS);
                log.info("User : [{}] for customer : [{}] , has no tags assigned.No assets will be provided by API.NO ACCESS", userUuid, customerUuid);
            }
        }
        return tags;
    }


    public String getScopedTagsFromPortal(String customerUuid, String userUuid) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
        headers.add("Accept", MediaType.APPLICATION_JSON.toString());
        HttpEntity httpEntity = new HttpEntity(headers);
        String url = config.getGetScopedTagsAPI() + "/" + customerUuid + "/" + userUuid;
        ResponseEntity<UserScopedTagsResponse> scopedTagResponse = null;
        try {
            log.info("hitting portal back office api to get tag scoped for this user with url : [{}]", url);
            scopedTagResponse = this.restTemplate.exchange(url, HttpMethod.GET, httpEntity, UserScopedTagsResponse.class);
            log.info("Response from portal is : [{}]", scopedTagResponse);
        } catch (RestClientException e) {
            monitoringConfig.getPortalBoApiExecExcepionCount().increment();
            log.error("Error while calling Scoped Tags API to fetch scopedTags URL : [{}", url, e);
            throw new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API, "Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + " with error : " + e.getMessage());
        }
        if (scopedTagResponse == null || scopedTagResponse.getStatusCode() != HttpStatus.OK) {
            throw new RetriableException("Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + "With Response : " + scopedTagResponse + ".Will be retried.");
        }
        if (!"na".equalsIgnoreCase(scopedTagResponse.getBody().getError())) {
            log.error("Error while calling Scoped Tags API for customerUuid [{}] and user Uuid : [{}].API responded with error : [{}]", customerUuid, userUuid, scopedTagResponse.getBody().getError());
            throw new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API, "Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + " with error : " + scopedTagResponse.getBody().getError());
        }
        return scopedTagResponse.getBody().getScopedTagIds();
    }

}
