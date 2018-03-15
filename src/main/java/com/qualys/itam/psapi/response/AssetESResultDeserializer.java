package com.qualys.itam.psapi.response;


import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.*;
import com.qualys.itam.psapi.model.elasticsearch.IPInterface;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;

import java.io.IOException;
import java.util.ArrayList;

import com.qualys.itam.psapi.model.elasticsearch.*;


public class AssetESResultDeserializer extends StdDeserializer<ITAMPSAssetSearchResult> {

    public AssetESResultDeserializer() {
        this(null);
    }

    public AssetESResultDeserializer(Class<?> vc) {
        super(vc);
    }

    @Override
    public ITAMPSAssetSearchResult deserialize(JsonParser jp, DeserializationContext deserializer)
            throws IOException {
        ITAMPSAssetSearchResult itamAssetSearchResult = new ITAMPSAssetSearchResult();
        JsonNode node = jp.getCodec().readTree(jp);


        PSAssetInfo assetInfo = new PSAssetInfo();
        String lastLogon = null;
        ArrayList<IPInterface> ipInterfaces = new ArrayList<IPInterface>();
        ArrayList<TagInfo> tags = new ArrayList<TagInfo>();


        // Asset Info
        if (null != node.get("asset")) {
            ObjectNode assetNode = (ObjectNode) node.get("asset");
            // Check if assetNode is non-null and retrieve field values of interest from assetNode.
            if (assetNode != null) {

                // asset name
                TextNode assetNameNode = (TextNode) assetNode.get("name");
                if (assetNameNode != null) {
                    String assetName = assetNameNode.asText();
                    assetInfo.setName(assetName);
                }

                //last Logged on user
                TextNode lastLoggedOnNode = (TextNode) assetNode.get("lastLoggedOnUser");
                if (lastLoggedOnNode != null) {
                    lastLogon = lastLoggedOnNode.asText();

                }

                // Tags
                for (JsonNode thisIpNode : assetNode.get("tag")) {
                    IntNode tagIdNode = (IntNode) thisIpNode.get("id");
                    if (tagIdNode != null) {
                        long tagId = tagIdNode.asLong();
                        TagInfo currTagObj = new TagInfo();
                        currTagObj.setTagId (tagId);
                        tags.add(currTagObj);
                    }
                }
            }

        }


        // IP Interfaces
        for (JsonNode thisIpNode : node.get("interface")) {
            TextNode curripv4AddrNode = (TextNode) thisIpNode.get("addressIpV4");
            TextNode curripv6AddrNode = (TextNode) thisIpNode.get("addressIpV6");
            TextNode currdnsHostNameNode = (TextNode) thisIpNode.get("hostname");

            IPInterface currIPInterface = new IPInterface();

            if (curripv4AddrNode != null) {
                String curripv4Addr = curripv4AddrNode.asText();
                currIPInterface.setAddressIpV4(curripv4Addr);
            }

            if (curripv6AddrNode != null) {
                String curripv6Addr = curripv6AddrNode.asText();
                currIPInterface.setAddressIpV6(curripv6Addr);
            }

            if (currdnsHostNameNode != null) {
                String currdnsHostName = currdnsHostNameNode.asText();
                currIPInterface.setHostname(currdnsHostName);
            }
            ipInterfaces.add(currIPInterface);
        }
        assetInfo.setIpInterfaces(ipInterfaces);

        // OS Info
        OSInfo osInfo = new OSInfo();
        ObjectNode osNode = (ObjectNode) node.get("operatingSystem");

        if (osNode != null) {

            TextNode osFullNameNode = (TextNode) osNode.get("fullName");
            if (osFullNameNode != null) {
                osInfo.setFullName(osFullNameNode.asText());
            }

            TextNode osProductNameNode = (TextNode) osNode.get("name");
            if (osProductNameNode != null) {
                osInfo.setOsProductName(osProductNameNode.asText());
            }

            TextNode osEditionNode = (TextNode) osNode.get("edition");
            if (osEditionNode != null) {
                osInfo.setOsEdition(osEditionNode.asText());
            }

            TextNode osMarketVersionNode = (TextNode) osNode.get("marketVersion");
            if (osMarketVersionNode != null) {
                osInfo.setOsMarketVersion(osMarketVersionNode.asText());
            }

            TextNode osVersionNode = (TextNode) osNode.get("version");
            if (osVersionNode != null) {
                osInfo.setOsVersion(osVersionNode.asText());
            }

            TextNode osUpdateNode = (TextNode) osNode.get("update");
            if (osUpdateNode != null) {
                osInfo.setOsUpdate(osUpdateNode.asText());
            }

            TextNode osCategory1Node = (TextNode) osNode.get("category1");
            if (osCategory1Node != null) {
                osInfo.setOsCategory1(osCategory1Node.asText());
            }

            TextNode osCategory2Node = (TextNode) osNode.get("category2");
            if (osCategory2Node != null) {
                osInfo.setOsCategory2(osCategory2Node.asText());
            }

            ObjectNode osConfidenceNode = (ObjectNode) osNode.get("confidence");

            if (osConfidenceNode != null) {
                TextNode osConfidenceLevelNode = (TextNode) osConfidenceNode.get("level");
                if (osConfidenceLevelNode != null) {
                    osInfo.setOsConfidenceLevel(osConfidenceLevelNode.asText());
                }

                TextNode osConfidencePercentageNode = (TextNode) osConfidenceNode.get("percentage");
                if (osConfidencePercentageNode != null) {
                    osInfo.setOsConfidencePercentage(osConfidencePercentageNode.asDouble());
                }
            }

        }

        // HW Info
        HardwareInfo hwInfoDTO = new HardwareInfo();
        ObjectNode hwInfoNode = (ObjectNode) node.get("hardware");

        if ( hwInfoNode != null ) {

            TextNode hwFullNameNode = (TextNode) hwInfoNode.get("fullName");
            if (hwFullNameNode != null) {
                hwInfoDTO.setFullName(hwFullNameNode.asText());
            }

            TextNode hwProductNameNode = (TextNode) hwInfoNode.get("product");
            if (hwProductNameNode != null) {
                hwInfoDTO.setHwProductName(hwProductNameNode.asText());
            }

            TextNode hwProductModelNode = (TextNode) hwInfoNode.get("model");
            if (hwProductModelNode != null) {
                hwInfoDTO.setHwProductModel(hwProductModelNode.asText());
            }

            TextNode hwCategory1Node = (TextNode) hwInfoNode.get("category1");
            if (hwCategory1Node != null) {
                hwInfoDTO.setHwCategory1(hwCategory1Node.asText());
            }

            TextNode hwCategory2Node = (TextNode) hwInfoNode.get("category2");
            if (hwCategory2Node != null) {
                hwInfoDTO.setHwCategory2(hwCategory2Node.asText());
            }

            ObjectNode hwConfidenceNode = (ObjectNode) hwInfoNode.get("confidence");

            if (hwConfidenceNode != null) {
                TextNode hwConfidenceLevelNode = (TextNode) hwConfidenceNode.get("level");
                if (hwConfidenceLevelNode != null) {
                    hwInfoDTO.setHwConfidenceLevel(hwConfidenceLevelNode.asText());
                }

                DoubleNode hwConfidencePercentageNode = (DoubleNode) hwConfidenceNode.get("percentage");
                if (hwConfidencePercentageNode != null) {
                    hwInfoDTO.setHwConfidencePercentage(hwConfidencePercentageNode.asDouble());
                }
            }
        }

        // Place-holder for Activity
        AssetActivity assetActivityDTO =  new AssetActivity();
        ObjectNode activityInfoNode = (ObjectNode) node.get("activity");

        if ( activityInfoNode != null ) {
            TextNode activitySourceNode = (TextNode) activityInfoNode.get("source");
            if (activitySourceNode != null) {
                assetActivityDTO.setSource(activitySourceNode.asText());
            }

            LongNode activityLastScanDateNode = (LongNode) activityInfoNode.get("lastScanDate");
            if (activityLastScanDateNode != null) {
                assetActivityDTO.setLastScannedDate(activityLastScanDateNode.asLong());
            }

        }

        itamAssetSearchResult.setId(node.get("leid").asText());
        itamAssetSearchResult.setAsset(assetInfo);
        itamAssetSearchResult.setOperatingSystem(osInfo);
        itamAssetSearchResult.setHardware(hwInfoDTO);
        itamAssetSearchResult.setLastLogon(lastLogon);
        itamAssetSearchResult.setActivity(assetActivityDTO);
        itamAssetSearchResult.setTag(tags);
        return itamAssetSearchResult;
    }

}