package com.qualys.itam.psapi.service.asset.details;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.cache.caches.TagCache;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;

import com.qualys.itam.psapi.cassandra.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import com.qualys.itam.psapi.response.asset.details.AssetDetailsResponse;
import com.qualys.itam.schema.dto.TagDto;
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
            log.error("Error occurred while fetching record from Cassandra");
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

    /**
     * This method is for building response for Asset Attributes
     * @param assetDetails
     */
    /* private void buildResponseForAssetAttributes(AssetDetails assetDetails){
     System.out.print("Asset details response is "+ assetDetails);
     if(assetDetails != null){
         AssetDetailsResponse assetDetailsResponse = new AssetDetailsResponse();
         assetDetailsResponse.setCustomerUUID(assetDetails.getCustomerUUID());
         assetDetailsResponse.setAssetUUID(assetDetails.getAssetUUID());
         assetDetailsResponse.setLeId(assetDetails.getLeId());
         assetDetailsResponse.setHwIds(assetDetails.getHwIds());
         assetDetailsResponse.setHwUnmappedIds(assetDetails.getHwUnmappedIds());
         assetDetailsResponse.setOsIds(assetDetails.getOsIds());
         assetDetailsResponse.setOsUnmappedIds(assetDetails.getOsUnmappedIds());
         assetDetailsResponse.setServiceIds(assetDetails.getServiceIds());
         assetDetailsResponse.setServiceUnmappedIds(assetDetails.getServiceUnmappedIds());
         assetDetailsResponse.setUnmappedId(assetDetails.getUnmappedId());
         assetDetailsResponse.setLastModifiedDate(assetDetails.getLastModifiedDate());

         // setting asset information

         PSAsset psAsset = assetDetails.getAsset();
         if(psAsset != null){

             com.qualys.itam.psapi.response.asset.details.PSAsset psAssetObj = new com.qualys.itam.psapi.response.asset.details.PSAsset();

             psAssetObj.setAssetUUID(psAsset.getAssetUUID());
             psAssetObj.setCustomerUUID(psAsset.getCustomerUUID());
             psAssetObj.setHostName(psAsset.getHostName());
             psAssetObj.setAddress(psAsset.getAddress());
             psAssetObj.setMacAddress(psAsset.getMacAddress());
             psAssetObj.setName(psAsset.getName());
             psAssetObj.setNetbiosName(psAsset.getNetbiosName());
             psAssetObj.setLastLoggedOnUser(psAsset.getLastLoggedOnUser());
             psAssetObj.setMostFrequentUser(psAsset.getMostFrequentUser());
             psAssetObj.setFqdn(psAsset.getFqdn());
             psAssetObj.setDomainName(psAsset.getDomainName());

             assetDetailsResponse.setAsset(psAssetObj);

         }



         // set openPorts

         Set<PSPort> psPortSet = assetDetails.getOpenPorts();
         Set<com.qualys.itam.psapi.response.asset.details.PSPort> psPortResSet = new HashSet<>();

         if(psPortSet != null){
             for( PSPort psPort : psPortSet) {

                 com.qualys.itam.psapi.response.asset.details.PSPort psPortRes = new com.qualys.itam.psapi.response.asset.details.PSPort();

                 psPortRes.setId(psPort.getId());
                 psPortRes.setPort(psPort.getPort());
                 psPortRes.setProtocol(psPort.getProtocol());
                 psPortRes.setServiceFamily(psPort.getServiceFamily());
                 psPortRes.setDetectedService(psPort.getDetectedService());
                 psPortRes.setDescription(psPort.getDescription());
                 psPortRes.setTimestamp(psPort.getTimestamp());

                 psPortResSet.add(psPortRes);
             }

             assetDetailsResponse.setOpenPorts(psPortResSet);

         }

         //Setting psInventory attributes

         Set<PSInterface> psInterfaceSet = assetDetails.getInterfaces();
         Set<com.qualys.itam.psapi.response.asset.details.PSInterface> psInterfacesResSet = new HashSet<>();
         for( PSInterface psInterface : psInterfaceSet){
             if(psInterface != null){

                 com.qualys.itam.psapi.response.asset.details.PSInterface psInterfaceTemp = new com.qualys.itam.psapi.response.asset.details.PSInterface();

                 psInterfaceTemp.setHostname(psInterface.getHostname());
                 psInterfaceTemp.setAddress(psInterface.getAddress());
                 psInterfaceTemp.setMacAddress(psInterface.getMacAddress());
                 psInterfaceTemp.setSeenByArp(psInterface.getSeenByArp());
                 psInterfaceTemp.setSeenByDHCP(psInterface.getSeenByDHCP());
                 psInterfaceTemp.setTimestamp(psInterface.getTimestamp());
                 psInterfaceTemp.setIsActive(psInterface.getIsActive());
                 psInterfaceTemp.setInactiveTimestamp(psInterface.getInactiveTimestamp());
                 psInterfaceTemp.setReleasedAddress(psInterface.getReleasedAddress());
                 psInterfaceTemp.setManufacturer(psInterface.getManufacturer());
                 psInterfaceTemp.setMacIntroDate(psInterface.getMacIntroDate());
                 psInterfaceTemp.setCurrentAddressIpV4(psInterface.getCurrentAddressIpV4());
                 psInterfaceTemp.setCurrentAddressIpV6(psInterface.getCurrentAddressIpV6());
                 psInterfaceTemp.setPreviousAddresses(psInterface.getPreviousAddresses());

                 psInterfacesResSet.add(psInterfaceTemp);

             }
         }
         assetDetailsResponse.setInterfaces(psInterfacesResSet);


         // Setting up ps Hardware

         com.qualys.itam.ps.common.schema.datastax.udts.PSHardware psHardwareSch = assetDetails.getHardware();

         PSHardware psHardware = new PSHardware();
         psHardware.setId(psHardwareSch.getId());
         psHardware.setFullName(psHardwareSch.getFullName());
         psHardware.setName(psHardwareSch.getName());
         psHardware.setCategoryId(psHardwareSch.getCategoryId());
         psHardware.setCategoryType(psHardwareSch.getCategoryType());
         psHardware.setCategory(psHardwareSch.getCategory());




     }




    }*/

}
