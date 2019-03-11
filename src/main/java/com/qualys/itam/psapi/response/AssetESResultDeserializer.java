package com.qualys.itam.psapi.response;


import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.*;
import com.qualys.itam.psapi.model.elasticsearch.IPInterface;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;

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
        String assetUUID = null;
        String leId = null;


        // Asset Info
        JsonNode jsonAssetNode = node.get("asset");
        if (null != jsonAssetNode && !(jsonAssetNode instanceof NullNode)) {
            ObjectNode assetNode = (ObjectNode) node.get("asset");
            // Check if assetNode is non-null and retrieve field values of interest from assetNode.
            if (assetNode != null) {

                if (!(assetNode.get("name").getNodeType().equals(JsonNodeType.NULL))) {
                    // asset name
                    TextNode assetNameNode = (TextNode) assetNode.get("name");
                    if (assetNameNode != null) {
                        String assetName = assetNameNode.asText();
                        assetInfo.setName(assetName);
                    }
                }

                //last Logged on user
                if (!(assetNode.get("lastLoggedOnUser").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode lastLoggedOnNode = (TextNode) assetNode.get("lastLoggedOnUser");
                    if (lastLoggedOnNode != null) {
                        lastLogon = lastLoggedOnNode.asText();

                    }
                }


                // Tags
                if (assetNode.get("tag") != null) {
                    for (JsonNode thisIpNode : assetNode.get("tag")) {
                        if (!(thisIpNode.get("id").getNodeType().equals(JsonNodeType.NULL))) {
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

            }

        }


        // IP Interfaces
        if (node.get("interface") != null) {
            for (JsonNode thisIpNode : node.get("interface")) {
                TextNode curripv4AddrNode = null;
                TextNode curripv6AddrNode = null;
                TextNode currdnsHostNameNode = null;
                TextNode currMacAddressNode = null;
                ArrayNode currAddressesNode = null;

                if (!(thisIpNode.get("addressIpV4").getNodeType().equals(JsonNodeType.NULL))) {
                    curripv4AddrNode = (TextNode) thisIpNode.get("addressIpV4");
                }

                if (!(thisIpNode.get("addressIpV6").getNodeType().equals(JsonNodeType.NULL))) {
                    curripv6AddrNode = (TextNode) thisIpNode.get("addressIpV6");
                }

                if (!(thisIpNode.get("hostname").getNodeType().equals(JsonNodeType.NULL))) {
                    currdnsHostNameNode = (TextNode) thisIpNode.get("hostname");
                }

                if (!(thisIpNode.get("macAddress").getNodeType().equals(JsonNodeType.NULL))) {
                    currMacAddressNode = (TextNode) thisIpNode.get("macAddress");
                }


                IPInterface currIPInterface = new IPInterface();

                if (curripv4AddrNode != null) {
                    String curripv4Addr = curripv4AddrNode.asText();
                   // currIPInterface.setAddressIpV4(curripv4Addr);
                } else {
                    if (!(thisIpNode.get("address").getNodeType().equals(JsonNodeType.NULL))) {
                        currAddressesNode = (ArrayNode) thisIpNode.get("address");
                        if (currAddressesNode != null) {
                            String curripAddr = currAddressesNode.get(0).asText();

                            // Determine if the address is an ipv4 or ipv6 address
                            try {
                                if (curripAddr != null) {
                                    InetAddress addressTmp = InetAddress.getByName(curripAddr);
                                   /* if (addressTmp instanceof Inet4Address) {
                                        currIPInterface.setAddressIpV4(curripAddr);
                                    } else if (addressTmp instanceof Inet6Address) {
                                        currIPInterface.setAddressIpV6(curripAddr);
                                    }*/
                                }
                            } catch (Exception e) {

                            }
                        }
                    }
                }

                if (curripv6AddrNode != null) {
                    String curripv6Addr = curripv6AddrNode.asText();
                   // currIPInterface.setAddressIpV6(curripv6Addr);
                }

                if (currdnsHostNameNode != null) {
                    String currdnsHostName = currdnsHostNameNode.asText();
                    currIPInterface.setHostname(currdnsHostName);
                }

                if (currMacAddressNode != null) {
                    String currMacAddress = currMacAddressNode.asText();
                    currIPInterface.setMacAddress(currMacAddress);
                }

                ipInterfaces.add(currIPInterface);
            }
            assetInfo.setIpInterfaces(ipInterfaces);
        }


        // OS Info
        OSInfo osInfo = new OSInfo();
        JsonNode osJsonNode = node.get("operatingSystem");
        if (null != osJsonNode && !(osJsonNode instanceof NullNode)) {
            ObjectNode osNode = (ObjectNode) osJsonNode;

            if (osNode != null) {

                if (!(osNode.get("fullName").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osFullNameNode = (TextNode) osNode.get("fullName");
                    if (osFullNameNode != null) {
                        osInfo.setFullName(osFullNameNode.asText());
                    }
                }

                if (!(osNode.get("name").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osProductNameNode = (TextNode) osNode.get("name");
                    if (osProductNameNode != null) {
                        osInfo.setOsProductName(osProductNameNode.asText());
                    }
                }

                if (!(osNode.get("edition").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osEditionNode = (TextNode) osNode.get("edition");
                    if (osEditionNode != null) {
                        osInfo.setOsEdition(osEditionNode.asText());
                    }
                }


                if (!(osNode.get("marketVersion").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osMarketVersionNode = (TextNode) osNode.get("marketVersion");
                    if (osMarketVersionNode != null) {
                        osInfo.setOsMarketVersion(osMarketVersionNode.asText());
                    }
                }


                if (!(osNode.get("version").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osVersionNode = (TextNode) osNode.get("version");
                    if (osVersionNode != null) {
                        osInfo.setOsVersion(osVersionNode.asText());
                    }
                }


                if (!(osNode.get("update").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osUpdateNode = (TextNode) osNode.get("update");
                    if (osUpdateNode != null) {
                        osInfo.setOsUpdate(osUpdateNode.asText());
                    }
                }


                if (!(osNode.get("category1").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osCategory1Node = (TextNode) osNode.get("category1");
                    if (osCategory1Node != null) {
                        osInfo.setOsCategory1(osCategory1Node.asText());
                    }
                }

                if (!(osNode.get("category2").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode osCategory2Node = (TextNode) osNode.get("category2");
                    if (osCategory2Node != null) {
                        osInfo.setOsCategory2(osCategory2Node.asText());
                    }
                }


                if (!(osNode.get("confidence").getNodeType().equals(JsonNodeType.NULL))) {
                    ObjectNode osConfidenceNode = (ObjectNode) osNode.get("confidence");

                    if (osConfidenceNode != null) {

                        if (!(osConfidenceNode.get("level").getNodeType().equals(JsonNodeType.NULL))) {
                            TextNode osConfidenceLevelNode = (TextNode) osConfidenceNode.get("level");
                            if (osConfidenceLevelNode != null) {
                                osInfo.setOsConfidenceLevel(osConfidenceLevelNode.asText());
                            }
                        }

                        if (!(osConfidenceNode.get("percentage").getNodeType().equals(JsonNodeType.NULL))) {
                            DoubleNode osConfidencePercentageNode = (DoubleNode) osConfidenceNode.get("percentage");
                            if (osConfidencePercentageNode != null) {
                                osInfo.setOsConfidencePercentage(osConfidencePercentageNode.asDouble());
                            }
                        }

                    }

                }
            }
        }


        // HW Info
        HardwareInfo hwInfoDTO = new HardwareInfo();
        JsonNode hwJsonNode = node.get("hardware");
        if (null != hwJsonNode && !(hwJsonNode instanceof NullNode)) {
            ObjectNode hwInfoNode = (ObjectNode) hwJsonNode;

            if ( hwInfoNode != null ) {

                if (!(hwInfoNode.get("fullName").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode hwFullNameNode = (TextNode) hwInfoNode.get("fullName");
                    if (hwFullNameNode != null) {
                        hwInfoDTO.setFullName(hwFullNameNode.asText());
                    }
                }


                if (!(hwInfoNode.get("product").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode hwProductNameNode = (TextNode) hwInfoNode.get("product");
                    if (hwProductNameNode != null) {
                        hwInfoDTO.setHwProductName(hwProductNameNode.asText());
                    }

                }


                if (!(hwInfoNode.get("model").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode hwProductModelNode = (TextNode) hwInfoNode.get("model");
                    if (hwProductModelNode != null) {
                        hwInfoDTO.setHwProductModel(hwProductModelNode.asText());
                    }
                }


                if (!(hwInfoNode.get("category1").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode hwCategory1Node = (TextNode) hwInfoNode.get("category1");
                    if (hwCategory1Node != null) {
                        hwInfoDTO.setHwCategory1(hwCategory1Node.asText());
                    }

                }


                if (!(hwInfoNode.get("category2").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode hwCategory2Node = (TextNode) hwInfoNode.get("category2");
                    if (hwCategory2Node != null) {
                        hwInfoDTO.setHwCategory2(hwCategory2Node.asText());
                    }

                }


                if ((hwInfoNode.get("confidence") != null) && (!(hwInfoNode.get("confidence").getNodeType().equals(JsonNodeType.NULL))) ) {
                    ObjectNode hwConfidenceNode = (ObjectNode) hwInfoNode.get("confidence");

                    if (hwConfidenceNode != null) {
                        if (!(hwConfidenceNode.get("level").getNodeType().equals(JsonNodeType.NULL))) {
                            TextNode hwConfidenceLevelNode = (TextNode) hwConfidenceNode.get("level");
                            if (hwConfidenceLevelNode != null) {
                                hwInfoDTO.setHwConfidenceLevel(hwConfidenceLevelNode.asText());
                            }

                        }


                        if (!(hwConfidenceNode.get("percentage").getNodeType().equals(JsonNodeType.NULL))) {
                            DoubleNode hwConfidencePercentageNode = (DoubleNode) hwConfidenceNode.get("percentage");
                            if (hwConfidencePercentageNode != null) {
                                hwInfoDTO.setHwConfidencePercentage(hwConfidencePercentageNode.asDouble());
                            }

                        }

                    }

                }

            }
        }


        // Place-holder for Activity
        AssetActivity assetActivityDTO =  new AssetActivity();

        if ( (node.get("lastSeen") != null) && (!(node.get("lastSeen").getNodeType().equals(JsonNodeType.NULL))) ) {
            LongNode activityLastScanDateNode = (LongNode) node.get("lastSeen");
            if (activityLastScanDateNode != null) {
                assetActivityDTO.setLastScannedDate(activityLastScanDateNode.asLong());
            }
        }

        if ( (node.get("firstSeen") != null) && (!(node.get("firstSeen").getNodeType().equals(JsonNodeType.NULL))) ) {
            LongNode activityFirstSeenNode = (LongNode) node.get("firstSeen");
            if (activityFirstSeenNode != null) {
                assetActivityDTO.setFirstSeen(activityFirstSeenNode.asLong());
            }
        }

        if (null!= node.get("inventory") && !(node.get("inventory") instanceof NullNode)) {
            ObjectNode inventoryInfoNode = (ObjectNode) node.get("inventory");
            if ( inventoryInfoNode != null ) {
                if (!(inventoryInfoNode.get("source").getNodeType().equals(JsonNodeType.NULL))) {
                    TextNode inventorySourceNode = (TextNode) inventoryInfoNode.get("source");
                    if (inventorySourceNode != null) {
                        assetActivityDTO.setSource(inventorySourceNode.asText());
                    }
                }
            }
        }

        if ( (node.get("assetUUID") != null) && (!(node.get("assetUUID").getNodeType().equals(JsonNodeType.NULL))) ) {
            TextNode assetUUIDNode = (TextNode) node.get("assetUUID");
            if (assetUUIDNode != null) {
                assetUUID = node.get("assetUUID").asText();
            }
        }

        if ( (node.get("leId") != null) && (!(node.get("leId").getNodeType().equals(JsonNodeType.NULL))) ) {
            TextNode leIdNode = (TextNode) node.get("leId");
            if (leIdNode != null) {
                leId = node.get("leId").asText();
            }
        }

        itamAssetSearchResult.setAssetUUID(assetUUID);
        itamAssetSearchResult.setLeid(leId);
        itamAssetSearchResult.setAsset(assetInfo);
        itamAssetSearchResult.setOperatingSystem(osInfo);
        itamAssetSearchResult.setHardware(hwInfoDTO);
        itamAssetSearchResult.setLastLogon(lastLogon);
        itamAssetSearchResult.setActivity(assetActivityDTO);
        itamAssetSearchResult.setTag(tags);
        return itamAssetSearchResult;
    }

}