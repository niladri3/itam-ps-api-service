package com.qualys.itam.psapi.provider;
import com.qualys.itam.cache.config.CacheConfiguration;
import com.qualys.itam.psapi.cache.UserTagCache;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.exception.RetriableException;
import com.qualys.itam.psapi.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static com.qualys.itam.psapi.util.ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API;

/**
 * A Service to provide Scoped tags for a user
 *
 * @author dkumar
 */
@Slf4j
@Component
public class UserTagProvider {

    public static final long NO_TAGS_ASSIGNED_FILTER_NO_ACCESS = -9;


    @Autowired
    UserTagCache userTagCache;

    @Autowired
    ElasticSearchConfig config;

    @Qualifier("elasticRetryTemplate")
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
        log.info("Tag id's in cache [{}] and time for ttl is [{}] for customerUUID [{}] and userUUID[{}]",tags,config.getScopedTagsTtl(),customerUuid,userUuid);
        if (StringUtils.isEmpty(tags)) {
            tags = retryTemplate.execute(
                    retryContext -> getScopedTagsFromPortal(customerUuid, userUuid),
                    retryCallback -> {
                        log.error("Exception while fetching for User Scoped Tags for Customer UUID : [{}] , User UUID : [{}] ", customerUuid, userUuid, retryCallback.getLastThrowable());
                        return null;
                    }
            );
            if (userUuid != null && !StringUtils.isEmpty(tags)) {
                log.info("Tag id's from portal [{}] and time for ttl is [{}] for customerUUID [{}] and userUUID[{}]", tags, config.getScopedTagsTtl(), customerUuid, userUuid);
                userTagCache.put(userUuid, tags, config.getScopedTagsTtl());
            }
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
            log.info("hitting portal back office api to get tag scoped for this user with url : [{}]" ,url);
            scopedTagResponse = this.restTemplate.exchange(url, HttpMethod.GET, httpEntity, UserScopedTagsResponse.class);
            log.info("Response from portal is [{}]", scopedTagResponse);
        } catch (RestClientException e) {
            monitoringConfig.getPortalBoApiExecExcepionCount().increment();
            log.error("Error while calling Scoped Tags API to fetch scopedTags URL : [{}", url, e);
            throw new ServiceException(FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API, "Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + " with error : " + e.getMessage());
        }
        if (scopedTagResponse == null || scopedTagResponse.getStatusCode() != HttpStatus.OK) {
            throw new RetriableException("Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + "With Response : " + scopedTagResponse + ".Will be retried.");
        }
        if (!"na".equalsIgnoreCase(scopedTagResponse.getBody().getError())) {
            log.error("Error while calling Scoped Tags API for customerUuid [{}] and user Uuid : [{}].API responded with error : [{}]", customerUuid, userUuid, scopedTagResponse.getBody().getError());
            throw new ServiceException(FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API, "Error in calling Scoped Tags API for customerUuid : " + customerUuid + " userUuid : " + userUuid + " with error : " + scopedTagResponse.getBody().getError());
        }
        return scopedTagResponse.getBody().getScopedTagIds();
    }

}
