package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/**
 * Created by sbihade on 03/2020
 */
public class TrafficDetailsDeserializerV2 extends StdDeserializer<TrafficDetailsV2> {
    protected TrafficDetailsDeserializerV2(Class<?> vc) {
        super(vc);
    }

    public TrafficDetailsDeserializerV2() {
        this(null);
    }

    @Override
    public TrafficDetailsV2 deserialize(JsonParser jp, DeserializationContext context) throws IOException, JsonProcessingException {
        TrafficDetailsV2 trafficDetails = new TrafficDetailsV2();
        String trafficType="";
        if(context!=null)
            trafficType=String.valueOf(context.findInjectableValue("traffic.type",null,null));
        JsonNode sourceNode = jp.getCodec().readTree(jp);

        /*
        * set common fields
        * */
        JsonNode timeStamp = sourceNode.get("timestamp");
        if (timeStamp != null && !(timeStamp instanceof NullNode)) {
            trafficDetails.setTimestamp(timeStamp.asLong());
        }
        JsonNode sourceAsset=sourceNode.get("sourceAsset");
        JsonNode destinationAsset=sourceNode.get("destinationAsset");

        if(destinationAsset!=null && !(destinationAsset instanceof NullNode)){
            JsonNode serverPort = destinationAsset.get("port");
            if (serverPort != null && !(serverPort instanceof NullNode)) {
                trafficDetails.setServerPort(serverPort.asInt());
            }
        }
        JsonNode protocol = sourceNode.get("protocol");
        if (protocol != null && !(protocol instanceof NullNode)) {
            trafficDetails.setProtocol(protocol.asText());
        }
        /*
        * set source/destination driven fields
        * */
        JsonNode sourceAddress = null;
        JsonNode destinationAddress = null;
        JsonNode destinationLabels = null;
        JsonNode sourceLabels =null;
        JsonNode sourceAssetStatus =null;
        JsonNode destinationAssetStatus = null;

        JsonNode rxBytes = sourceNode.get("rxBytes");
        JsonNode txBytes = sourceNode.get("txBytes");
        Long rxBytesValue=0L;
        Long txBytesValue=0L;
        String sourceAddressValue="";
        String destinationAddressValue="";
        String sourceAssetStatusValue="";
        String destinationAssetStatusValue="";
        Set<String> sourceLabelsValues = new HashSet<>();
        Set<String> destinationLabelsValues = new HashSet<>();

        if(rxBytes != null && !(rxBytes instanceof NullNode)) {
            rxBytesValue=rxBytes.asLong();
        }
        if(txBytes != null && !(txBytes instanceof NullNode)) {
            txBytesValue=txBytes.longValue();
        }
        if(sourceAsset!=null && !(sourceAsset instanceof NullNode)){
            sourceAddress = sourceAsset.get("address");
            sourceLabels = sourceAsset.get("labels");
            sourceAssetStatus = sourceAsset.get("assetStatus");
        }
        if(destinationAsset!=null && !(destinationAsset instanceof NullNode)){
            destinationAddress = destinationAsset.get("address");
            destinationLabels = destinationAsset.get("labels");
            destinationAssetStatus = destinationAsset.get("assetStatus");
        }
        if (sourceAddress != null && !(sourceAddress instanceof NullNode)) {
            sourceAddressValue=sourceAddress.asText();
        }
        if(destinationAddress != null && !(destinationAddress instanceof NullNode)) {
            destinationAddressValue= destinationAddress.asText();
        }
        if (destinationLabels != null && !(destinationLabels instanceof NullNode) && destinationLabels instanceof ArrayNode) {
            ArrayNode labelsArray = (ArrayNode) destinationLabels;
            for (JsonNode label : labelsArray) {
                destinationLabelsValues.add(label.asText());
            }
        }
        if (sourceLabels != null && !(sourceLabels instanceof NullNode) && sourceLabels instanceof ArrayNode) {
            ArrayNode labelsArray = (ArrayNode) sourceLabels;
             for (JsonNode label : labelsArray) {
                sourceLabelsValues.add(label.asText());
            }
        }
        if (sourceAssetStatus != null && !(sourceAssetStatus instanceof NullNode)) {
            sourceAssetStatusValue=sourceAssetStatus.asText();
        }
        if (destinationAssetStatus != null && !(destinationAssetStatus instanceof NullNode)) {
            destinationAssetStatusValue=destinationAssetStatus.asText();
        }
        if(trafficType!=null && trafficType.equalsIgnoreCase("server")){ //if asset is server
            trafficDetails.setTxBytes(rxBytesValue);
            trafficDetails.setRxBytes(txBytesValue);
            trafficDetails.setIpAddressTo(sourceAddressValue);
            trafficDetails.setIpAddressFrom(destinationAddressValue);
            trafficDetails.setClientLabels(destinationLabelsValues);
            trafficDetails.setServerLabels(sourceLabelsValues);
            trafficDetails.setAssetStatus(destinationAssetStatusValue);
        }else{//if asset is client
            trafficDetails.setTxBytes(txBytesValue);
            trafficDetails.setRxBytes(rxBytesValue);
            trafficDetails.setIpAddressTo(destinationAddressValue);
            trafficDetails.setIpAddressFrom(sourceAddressValue);
            trafficDetails.setClientLabels(sourceLabelsValues);
            trafficDetails.setServerLabels(destinationLabelsValues);
            trafficDetails.setAssetStatus(sourceAssetStatusValue);
        }
        return trafficDetails;
    }
}
