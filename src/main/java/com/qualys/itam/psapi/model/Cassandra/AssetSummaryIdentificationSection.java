package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetSummaryIdentificationSection {
    @JsonProperty
    private String hostName;

    @JsonProperty
    private String fqdn;

    @JsonProperty
    private String netbiosName;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private String ipv4Address;

    @JsonProperty
    private String ipv6Address;

    @JsonProperty
    private String assetId;

    @JsonProperty
    private boolean isActive;

    @JsonProperty
    private Long inactiveTimestamp;


}
