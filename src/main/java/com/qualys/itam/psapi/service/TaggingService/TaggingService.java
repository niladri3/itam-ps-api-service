package com.qualys.itam.psapi.service.TaggingService;

import com.qualys.itam.ps.common.cache.caches.CustomerCache;
import com.qualys.itam.ps.common.cache.caches.PSTagCache;
import com.qualys.itam.ps.common.cache.data.Customer;
import com.qualys.itam.ps.common.pojo.ReconciledData;
import com.qualys.itam.ps.common.pojo.TagData;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.repository.grc.CustomerRepository;
import lombok.extern.slf4j.Slf4j;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@Slf4j
public class TaggingService {

    @Autowired
    ElasticSearchConfig esConfig;
    @Autowired
    CustomerCache customerCache;
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    RetryTemplate retryTemplate;
    @Autowired
    RestTemplate restTemplate;
    @Autowired
    PSTagCache tagCache;
    public static final String PS_RESERVED_TYPE_TAG="PASSIVE_SCANNER_ROOT";
    public static final String UNMANAGED_RESERVED_TYPE_TAG="UNMANAGED_ROOT";
    public static final String PS_TAG_CACHE_KEY_SUFFIX="_PS";
    public static final String UNMANAGED_TAG_CACHE_KEY_SUFFIX="_UNMANAGED";

    public List<TagData> tagAssetAndFetchDetails(String customerUUID){
        List<TagData> tagDataList = new ArrayList<>();
        try {
            StringBuilder psTagCacheKey = new StringBuilder(customerUUID + PS_TAG_CACHE_KEY_SUFFIX);
            StringBuilder unmanagedTagCacheKey = new StringBuilder(customerUUID + UNMANAGED_TAG_CACHE_KEY_SUFFIX);
            TagData psTag=null;
            TagData unmanagedTag=null;

            try {
                psTag = retryTemplate.execute(retryContext -> {
                    return tagCache.get(psTagCacheKey.toString());
                });
                unmanagedTag = retryTemplate.execute(retryContext -> {
                    return tagCache.get(unmanagedTagCacheKey.toString());
                });
            }catch (Exception e){
                log.error("Error while fetching tag from cache for customer:[{}]",customerUUID,e);
                psTag=null;unmanagedTag=null;
            }
            if (psTag == null || unmanagedTag == null) {
                Long id = this.getCustomerId(customerUUID);

                ResponseEntity<Map> psTagData = retryTemplate.execute(retryContext -> this.callBOAPI(id, PS_RESERVED_TYPE_TAG));

                this.setTagData(psTagData, tagDataList, psTagCacheKey.toString());

                ResponseEntity<Map> unmanagedTagData = retryTemplate.execute(retryContext -> this.callBOAPI(id, UNMANAGED_RESERVED_TYPE_TAG));

                this.setTagData(unmanagedTagData, tagDataList, unmanagedTagCacheKey.toString());

                log.info("Tags psResponseObject:[{}]", psTagData);
                log.info("Tags unManagedResponseObject:[{}]", unmanagedTagData);
            } else {
                tagDataList.add(psTag);
                tagDataList.add(unmanagedTag);
            }
        }catch (Exception e){
            log.error("Error whiling tagging asset for customeruuid:[{}],assetuuid:[{}]",
                    customerUUID,tagDataList,e);
        }

        return tagDataList;

    }

    public Long getCustomerId(String uuid){
        Customer customer=retryTemplate.execute(retryContext -> customerCache.get(uuid));
        if(customer==null){
            customer=customerRepository.findByUUID(uuid);
            customer.setUuid(UUID.fromString(uuid));
            customerCache.put(uuid,customer);
        }
        return customer.getId();
    }
    public ResponseEntity<Map> callBOAPI(Long id, String tag){
        ResponseEntity<Map> responseObj=null;
        try {

            String plainCreds = esConfig.getPortalBOUserName() + ":" +
                    esConfig.getPassword();
            byte[] plainCredsBytes = plainCreds.getBytes();
            /*byte[] base64CredsBytes = Base64.encodeBase64(plainCredsBytes);
            String base64Creds = new String(base64CredsBytes);*/

            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Type", MediaType.APPLICATION_JSON.toString());
            headers.add("Accept", MediaType.APPLICATION_JSON_VALUE);

            //headers.add("Authorization", "Basic " + base64Creds);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("customers", new HashSet() {{
                add(id);
            }});
            jsonObject.put("reservedType", tag);
            HttpEntity httpEntity = new HttpEntity(jsonObject, headers);
            responseObj = restTemplate.exchange(esConfig.getPortalBoSysTagCreationEndpoint(), HttpMethod.POST,
                    httpEntity,Map.class);
        }catch (Exception e){
            throw  e;
        }
        return responseObj;

    }
    public void cacheCustomerTags(String key,TagData tag){
        retryTemplate.execute(retryContext -> {
            tagCache.put(key,tag);
            return null;
        }) ;
    }
    public void setTagData(ResponseEntity<Map> responseEntity, List<TagData> tagDataList, String key){
        if(responseEntity.getStatusCode()!=null && (responseEntity.getStatusCode()==HttpStatus.ACCEPTED
                || responseEntity.getStatusCode()==HttpStatus.OK)){
            Map tagDataMap=((Map)((Map.Entry)((responseEntity.getBody()).entrySet().iterator().next())).getValue());
            TagData tagData=new TagData();
            tagData.setId(Long.parseLong(tagDataMap.get("id").toString()));
            tagData.setUuid(UUID.fromString(tagDataMap.get("uuid").toString()));
            tagData.setName(tagDataMap.get("name").toString());
            tagData.setIsSystemTag(true);
            tagDataList.add(tagData);
            this.cacheCustomerTags(key,tagData);
        }
    }


}

