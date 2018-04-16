package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class TrafficSummaryDestPortServiceEntry {
    @JsonProperty
    private String protocol;

    @JsonProperty
    private int port;

    @JsonProperty
    private String service;

    @JsonProperty
    private String serviceDescritpion;

    @JsonProperty
    private Long ingressBytes;

    @JsonProperty
    private Long egressBytes;
}
