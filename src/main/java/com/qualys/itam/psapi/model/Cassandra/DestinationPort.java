package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.model.Cassandra.serialize.DestinationPortDeserializer;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@JsonDeserialize(using = DestinationPortDeserializer.class)
public class DestinationPort {
    @JsonProperty
    private int port;

    @JsonProperty
    private String protocol;

    @JsonProperty
    private String service;

    @JsonProperty
    private String serviceDescription;

    @JsonProperty
    private Long detectedOn;

    private String serviceFamily;
}
