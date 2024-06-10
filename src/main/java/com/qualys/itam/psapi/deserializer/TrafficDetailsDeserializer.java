package com.qualys.itam.psapi.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.LongNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.qualys.itam.psapi.response.TrafficDetailsEsResponse;

import java.io.IOException;

public class TrafficDetailsDeserializer extends StdDeserializer<TrafficDetailsEsResponse> {

    public TrafficDetailsDeserializer() {

        this(null);
    }

    public TrafficDetailsDeserializer(Class<?> vc) {
        super(vc);
    }

    @Override
    public TrafficDetailsEsResponse deserialize(JsonParser p, DeserializationContext ctxt) throws IOException, JsonProcessingException {

        JsonNode node = p.getCodec().readTree(p);

        TrafficDetailsEsResponse response = new TrafficDetailsEsResponse();
        if (node != null && !node.asText().equals("null")) {
            if (node.get("startTime") != null && !node.get("startTime").asText().equals("null")) {
                LongNode startTimeTextNode = (LongNode) node.get("startTime");
                if (startTimeTextNode != null) {
                    response.setStartTime(startTimeTextNode.asLong());
                }
            }
            if (node.get("endTime") != null && !node.get("endTime").asText().equals("null")) {
                LongNode endTimeTextNode = (LongNode) node.get("endTime");
                if (endTimeTextNode != null) {
                    response.setEndDate(endTimeTextNode.asLong());
                }
            }
            if (node.get("rxBytes") != null && !node.get("rxBytes").asText().equals("null")) {
                IntNode rxBytes = (IntNode) node.get("rxBytes");
                if (rxBytes != null) {
                    response.setStc(rxBytes.asLong());
                }
            }
            if (node.get("txBytes") != null && !node.get("txBytes").asText().equals("null")) {
                IntNode txBytes = (IntNode) node.get("txBytes");
                if (txBytes != null) {
                    response.setCts(txBytes.asLong());
                }
            }
            if (node.get("protocol") != null && !node.get("protocol").asText().equals("null")) {
                TextNode protocol = (TextNode) node.get("protocol");
                if (protocol != null) {
                    response.setProtocol(protocol.asText());
                }
            }
            if (node.get("flowCount") != null && !node.get("flowCount").asText().equals("null")) {
                IntNode flowCount = (IntNode) node.get("flowCount");
                if (flowCount != null) {
                    response.setConnCount(flowCount.intValue());
                }
            }
            if (node.get("detectedService") != null && !node.get("detectedService").asText().equals("null")) {
                TextNode service = (TextNode) node.get("detectedService");
                if (service != null) {
                    response.setService(service.asText());
                }
            }

            ObjectNode sourceAsset = (ObjectNode) node.get("sourceAsset");
            if (sourceAsset != null && !sourceAsset.equals("null")) {

                if (sourceAsset.get("address") != null && !sourceAsset.get("address").asText().equals("null")) {
                    TextNode clientAddress = (TextNode) sourceAsset.get("address");
                    if (clientAddress != null) {
                        response.setClientIp(clientAddress.asText());
                    }
                }
                if (sourceAsset.get("macAddress") != null && !sourceAsset.get("macAddress").asText().equals("null")) {
                    TextNode macAddress = (TextNode) sourceAsset.get("macAddress");
                    if (macAddress != null) {
                        response.setClientMacAddress(macAddress.asText());
                    }
                }
                if (sourceAsset.get("manufacturer") != null && !sourceAsset.get("manufacturer").asText().equals("null")) {
                    TextNode clientManufacturer = (TextNode) sourceAsset.get("manufacturer");
                    if (clientManufacturer != null) {
                        response.setClientManufacturer(clientManufacturer.asText());
                    }
                }
                if (sourceAsset.get("gatewayIp") != null && !sourceAsset.get("gatewayIp").asText().equals("null")) {
                    ArrayNode clientGatewayIp = (ArrayNode) sourceAsset.get("gatewayIp");
                    if (clientGatewayIp != null) {
                        for (JsonNode label : clientGatewayIp) {
                            response.getClientGatewayIp().add(label.asText());
                        }
                    }
                }

                if (sourceAsset.get("labels") != null && !sourceAsset.get("labels").asText().equals("null")) {
                    ArrayNode clientLabels = (ArrayNode) sourceAsset.get("labels");
                    if (clientLabels != null) {
                        for (JsonNode label : clientLabels) {
                            response.getClientLabels().add(label.asText());
                        }
                    }
                }

                if (sourceAsset.get("assetStatus") != null && !sourceAsset.get("assetStatus").asText().equals("null")) {
                    ArrayNode clientAssetStatus = (ArrayNode) sourceAsset.get("assetStatus");
                    if (clientAssetStatus != null) {
                        for (JsonNode assetStatus : clientAssetStatus) {
                            response.getClientAssetStatus().add(assetStatus.asText());
                        }
                    }
                }

            }

            if (node != null && !node.get("destinationAsset").asText().equals("null")) {
                ObjectNode destinationAsset = (ObjectNode) node.get("destinationAsset");
                if (destinationAsset != null || destinationAsset.asText().equals("null")) {

                    if (destinationAsset.get("address") != null && !destinationAsset.get("address").asText().equals("null")) {
                        TextNode serverAddress = (TextNode) destinationAsset.get("address");
                        if (serverAddress != null) {
                            response.setServerIp(serverAddress.asText());
                        }
                    }
                    if (destinationAsset.get("port") != null && !destinationAsset.get("port").asText().equals("null")) {
                        IntNode port = (IntNode) destinationAsset.get("port");
                        if (port != null) {
                            response.setServerPort(port.asInt());
                        }
                    }
                    if (destinationAsset.get("macAddress") != null && !destinationAsset.get("macAddress").asText().equals("null")) {
                        TextNode serverMacAddress = (TextNode) destinationAsset.get("macAddress");
                        if (serverMacAddress != null) {
                            response.setServerMacAddress(serverMacAddress.asText());
                        }
                    }
                    if (destinationAsset.get("manufacturer") != null && !destinationAsset.get("manufacturer").asText().equals("null")) {
                        TextNode serverManufacturer = (TextNode) destinationAsset.get("manufacturer");
                        if (serverManufacturer != null) {
                            response.setServerManufacturer(serverManufacturer.asText());
                        }

                    }
                    if (destinationAsset.get("gatewayIp") != null && !destinationAsset.get("gatewayIp").asText().equals("null")) {
                        ArrayNode serverGatewayIp = (ArrayNode) destinationAsset.get("gatewayIp");
                        if (serverGatewayIp != null) {
                            for (JsonNode label : serverGatewayIp) {
                                response.getServerGatewayIp().add(label.asText());
                            }
                        }
                    }

                    if (destinationAsset.get("labels") != null && !destinationAsset.get("labels").asText().equals("null")) {
                        ArrayNode serverLabels = (ArrayNode) destinationAsset.get("labels");
                        if (serverLabels != null) {
                            for (JsonNode label : serverLabels) {
                                response.getServerLabels().add(label.asText());
                            }
                        }
                    }

                    if (destinationAsset.get("assetStatus") != null && !destinationAsset.get("assetStatus").asText().equals("null")) {
                        ArrayNode serverAssetStatus = (ArrayNode) destinationAsset.get("assetStatus");
                        if (serverAssetStatus != null) {
                            for (JsonNode assetStatus : serverAssetStatus) {
                                response.getServerAssetStatus().add(assetStatus.asText());
                            }
                        }
                    }
                }


            }

        }

        return response;
    }
}
