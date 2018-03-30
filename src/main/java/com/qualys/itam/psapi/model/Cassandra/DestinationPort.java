package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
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
    private Double detectedOn;
}
