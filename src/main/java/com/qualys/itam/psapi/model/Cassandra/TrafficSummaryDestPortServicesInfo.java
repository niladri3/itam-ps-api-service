package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class TrafficSummaryDestPortServicesInfo {
    @JsonProperty
    private Long ingressBytes;

    @JsonProperty
    private Long egressBytes;

    @JsonProperty
    private List<TrafficSummaryDestPortServiceEntry> trafficSummaryDestPortServiceList;
}
