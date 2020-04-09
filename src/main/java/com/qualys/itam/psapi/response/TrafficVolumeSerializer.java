package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.qualys.itam.psapi.model.elasticsearch.TrafficVolume;

import java.io.IOException;
//Not utilized yet but would be needed.
public class TrafficVolumeSerializer extends StdSerializer<TrafficVolume> {
    TrafficVolumeSerializer(Class<TrafficVolume> trafficVolume){
        super(trafficVolume);
    }
    @Override
    public void serialize(TrafficVolume trafficVolume, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
        jsonGenerator.writeStartObject();
        jsonGenerator.writeStringField("timestamp", Long.toString(trafficVolume.getStartTime()));
        jsonGenerator.writeNumberField("txBytes", trafficVolume.getTxBytes());
        jsonGenerator.writeNumberField("rxBytes", trafficVolume.getRxBytes());
        jsonGenerator.writeEndObject();
    }
}
