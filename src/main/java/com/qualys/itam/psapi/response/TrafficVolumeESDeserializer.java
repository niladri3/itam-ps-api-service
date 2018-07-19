package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.NullNode;
import com.qualys.itam.psapi.model.elasticsearch.TrafficVolume;

import java.io.IOException;

/**
 * Created by shinge on 7/19/2018.
 */
public class TrafficVolumeESDeserializer extends StdDeserializer<TrafficVolume> {


    public TrafficVolumeESDeserializer(){
        this(null);
    }
    public TrafficVolumeESDeserializer(Class<?> vc) {
        super(vc);
    }

    @Override
    public TrafficVolume deserialize(JsonParser jp, DeserializationContext deserializer) throws IOException {
        JsonNode node = jp.getCodec().readTree(jp);
        TrafficVolume trafficInfo = null;

        if (node != null) {
            trafficInfo = new TrafficVolume();
            JsonNode ingressNode = node.get("rxBytes");
            if (null != ingressNode && !(ingressNode instanceof NullNode)) {
                trafficInfo.setRxBytes(ingressNode.asLong());
            }
            JsonNode egressNode = node.get("txBytes");
            if (null != egressNode && !(egressNode instanceof NullNode)) {
                trafficInfo.setTxBytes(egressNode.asLong());
            }
        }

        return trafficInfo;
    }
}
