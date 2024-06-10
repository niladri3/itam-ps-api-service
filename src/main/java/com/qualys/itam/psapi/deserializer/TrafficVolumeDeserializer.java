package com.qualys.itam.psapi.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.LongNode;
import com.qualys.itam.psapi.response.TrafficVolumeEsResponse;

import java.io.IOException;

public class TrafficVolumeDeserializer extends StdDeserializer<TrafficVolumeEsResponse> {


    TrafficVolumeDeserializer() {
        this(null);
    }

    public TrafficVolumeDeserializer(Class<?> vc) {
        super(vc);
    }

    @Override
    public TrafficVolumeEsResponse deserialize(JsonParser p, DeserializationContext ctxt) throws IOException, JsonProcessingException {

        JsonNode node = p.getCodec().readTree(p);

        TrafficVolumeEsResponse response = new TrafficVolumeEsResponse();
        if (node != null) {
            LongNode startTimeTextNode = (LongNode) node.get("startTime");
            if (startTimeTextNode != null) {
                response.setStartTime(startTimeTextNode.asLong());
            }
            LongNode endTimeTextNode = (LongNode) node.get("endTime");
            if (endTimeTextNode != null) {
                response.setEndDate(endTimeTextNode.asLong());
            }
            JsonNode rxBytes = node.get("rxBytes");
            if (rxBytes != null) {
                response.setStc(rxBytes.asLong());
            }

            JsonNode txBytes = node.get("txBytes");
            if (txBytes != null) {
                response.setCts(txBytes.asLong());
            }

        }

        return response;
    }
}
