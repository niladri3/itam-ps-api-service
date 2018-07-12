package com.qualys.itam.psapi.model.Cassandra.serialize;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.NullNode;
import com.qualys.itam.psapi.model.Cassandra.DestinationPort;

import java.io.IOException;

/**
 * Created by shinge on 7/11/2018.
 */
public class DestinationPortDeserializer extends StdDeserializer {

    private DestinationPortDeserializer() {
        this(null);
    }

    protected DestinationPortDeserializer(Class vc) {
        super(vc);
    }

    @Override
    public Object deserialize(JsonParser jsonParser, DeserializationContext context) throws IOException, JsonProcessingException {
        JsonNode node = jsonParser.getCodec().readTree(jsonParser);
        DestinationPort destinationPort = null;

        if (node != null) {
            destinationPort = new DestinationPort();
            JsonNode portNode = node.get("port");
            if (null != portNode && !(portNode instanceof NullNode)) {
                destinationPort.setPort(portNode.asInt());
            }
            JsonNode protocolNode = node.get("protocol");
            if (null != protocolNode && !(protocolNode instanceof NullNode)) {
                destinationPort.setProtocol(protocolNode.asText());
            }
            JsonNode description = node.get("description");
            if (null != description && !(description instanceof NullNode)) {
                destinationPort.setServiceDescription(description.asText());
            }
            JsonNode detectedService = node.get("detectedService");
            if (null != detectedService && !(detectedService instanceof NullNode)) {
                destinationPort.setService(detectedService.asText());
            }
            JsonNode serviceFamily = node.get("serviceFamily");
            if (null != serviceFamily && !(serviceFamily instanceof NullNode)) {
                destinationPort.setServiceFamily(serviceFamily.asText());
            }
            JsonNode detectedOn = node.get("timestamp");
            if (null != detectedOn && !(detectedOn instanceof NullNode)) {
                destinationPort.setDetectedOn(detectedOn.asLong());
            }
        }
        return destinationPort;
    }
}
