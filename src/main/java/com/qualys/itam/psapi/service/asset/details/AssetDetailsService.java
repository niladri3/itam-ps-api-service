package com.qualys.itam.psapi.service.asset.details;


import com.fasterxml.jackson.databind.ObjectMapper;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;

import com.qualys.itam.psapi.cache.TagCache;
import com.qualys.itam.psapi.model.TagDto;
import com.qualys.itam.psapi.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import com.qualys.itam.psapi.response.asset.details.AssetDetailsResponse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AssetDetailsService {

    @Autowired
    private ITAMAssetCassandraService itamPSAssetCassandraService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    TagCache tagCache;

    public AssetDetailsResponse getAssetAttributes(String customerUUID, String assetUUID) throws Exception {

        AssetDetails assetDetails = new AssetDetails();
        AssetDetailsResponse assetDetailsResponse = new AssetDetailsResponse();
        try {
             assetDetails = itamPSAssetCassandraService.getAssetAttributes(customerUUID, assetUUID);

        }catch (Exception e){
            log.error("Error occurred while fetching record from Cassandra, error message : {}, stackTrace : {}", e.getMessage(), e.getStackTrace());
            throw new Exception("Error occurred while feteching records from cassandra");
        }

        // buildResponseForAssetAttributes(assetDetails);

        try {

            // Setting up responses in to the final object

            assetDetailsResponse.setAssetDetails(assetDetails);

            //Fetching Tag information and building response with that
            if (assetDetails != null) {
                List<TagInfo> tagInfos = new ArrayList<>();
                if (assetDetails.getTagIds() != null) {
                    Set<Long> tgids = assetDetails.getTagIds();
                    if (!tgids.isEmpty()) {

                        Set<String> tgIdsString = tgids.stream().map(tgid -> Long.toString(tgid)).collect(Collectors.toSet());
                        List<String> rawTagData = tagCache.getMultiple(tgIdsString);

                        if (rawTagData != null && !rawTagData.isEmpty()) {
                            for (String tagDataString : rawTagData) {
                                try {
                                    if (tagDataString != null) {
                                        TagDto tagDto = objectMapper.readValue(tagDataString, TagDto.class);
                                        if (tagDto != null) {
                                            TagInfo tagInfo = new TagInfo();
                                            tagInfo.setTagId(tagDto.getTagId());
                                            tagInfo.setTagName(tagDto.getName());
                                            tagInfo.setBackgroundColor(tagDto.getBackgroundColor());
                                            tagInfo.setForegroundColor(tagDto.getForegroundColor());
                                            tagInfos.add(tagInfo);
                                        }
                                    }

                                } catch (Exception e) {
                                    log.info("Error while getting tag data from cache for tagids [{}]", tgIdsString);

                                }
                            }
                        }

                    }
                }
                assetDetailsResponse.setTag(tagInfos);
            }
        }catch (Exception e){
            log.error("Exception occurred while building the response ", e);
        }

        return assetDetailsResponse;
    }

}
