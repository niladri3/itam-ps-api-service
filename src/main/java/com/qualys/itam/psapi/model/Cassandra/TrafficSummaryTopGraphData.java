package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class TrafficSummaryTopGraphData {
    @JsonProperty
    private Long timestamp;

    @JsonProperty
    private Long ingressBytes;

    @JsonProperty
    private Long egressBytes;

}
