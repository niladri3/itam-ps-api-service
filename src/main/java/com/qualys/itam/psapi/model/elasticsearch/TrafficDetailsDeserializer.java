package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.qualys.itam.psapi.util.CollectionUtils;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Created by shinge on 8/7/2019.
 */
public class TrafficDetailsDeserializer extends StdDeserializer<TrafficDetails> {
    protected TrafficDetailsDeserializer(Class<?> vc) {
        super(vc);
    }

    public TrafficDetailsDeserializer() {
        this(null);
    }

    @Override
    public TrafficDetails deserialize(JsonParser jp, DeserializationContext context) throws IOException, JsonProcessingException {
        TrafficDetails trafficDetails = new TrafficDetails();
        JsonNode sourceNode = jp.getCodec().readTree(jp);

        JsonNode timeStamp = sourceNode.get("timestamp");
        if (timeStamp != null && !(timeStamp instanceof NullNode)) {
            trafficDetails.setTimestamp(timeStamp.asLong());
        }

        JsonNode serverPort = sourceNode.get("serverPort");
        if (serverPort != null && !(serverPort instanceof NullNode)) {
            trafficDetails.setServerPort(serverPort.asInt());
        }

        JsonNode protocol = sourceNode.get("protocol");
        if (protocol != null && !(protocol instanceof NullNode)) {
            trafficDetails.setProtocol(protocol.asText());
        }

        JsonNode ipAddressFrom = sourceNode.get("ipAddressFrom");
        if (ipAddressFrom != null && !(ipAddressFrom instanceof NullNode)) {
            trafficDetails.setIpAddressFrom(ipAddressFrom.asText());
        }

        JsonNode ipAddressTo = sourceNode.get("ipAddressTo");
        if(ipAddressTo != null && !(ipAddressTo instanceof NullNode)) {
            trafficDetails.setIpAddressTo(ipAddressTo.asText());
        }

        JsonNode hostName = sourceNode.get("hostName");
        if(hostName != null && !(hostName instanceof NullNode)) {
            trafficDetails.setHostName(hostName.asText());
        }

        JsonNode rxBytes = sourceNode.get("rxBytes");
        if(rxBytes != null && !(rxBytes instanceof NullNode)) {
            trafficDetails.setRxBytes(rxBytes.asLong());
        }

        JsonNode txBytes = sourceNode.get("txBytes");
        if(txBytes != null && !(txBytes instanceof NullNode)) {
            trafficDetails.setTxBytes(txBytes.asLong());
        }

        JsonNode isInventoryClient = sourceNode.get("isInventoryClient");
        if(isInventoryClient != null && !(isInventoryClient instanceof NullNode)) {
            trafficDetails.setIsInventoryClient(isInventoryClient.asBoolean());
        }

        JsonNode isInventoryServer = sourceNode.get("isInventoryServer");
        if(isInventoryServer != null && !(isInventoryServer instanceof NullNode)) {
            trafficDetails.setIsInventoryServer(isInventoryServer.asBoolean());
        }


        JsonNode clientLabels = sourceNode.get("clientLabels");
        if (clientLabels != null && !(clientLabels instanceof NullNode) && clientLabels instanceof ArrayNode) {
            ArrayNode labelsArray = (ArrayNode) clientLabels;
            Set<String> labels = new HashSet<>();

            for (JsonNode label : labelsArray) {
                labels.add(label.asText());
            }

            trafficDetails.setClientLabels(labels);
        }

        JsonNode serverLabels = sourceNode.get("serverLabels");
        if (serverLabels != null && !(serverLabels instanceof NullNode) && serverLabels instanceof ArrayNode) {
            ArrayNode labelsArray = (ArrayNode) serverLabels;
            Set<String> labels = new HashSet<>();

            for (JsonNode label : labelsArray) {
                labels.add(label.asText());
            }

            trafficDetails.setServerLabels(labels);
        }

        return trafficDetails;
    }
}
