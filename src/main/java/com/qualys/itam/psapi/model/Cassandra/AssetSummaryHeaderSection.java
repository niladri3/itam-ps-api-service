package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetSummaryHeaderSection {
    @JsonProperty
    private String hostName;

    @JsonProperty
    private String ipAddress;

    @JsonProperty
    private String osFullName;

    @JsonProperty
    private String osPublisher;

    @JsonProperty
    private String osProduct;

    @JsonProperty
    private String osEdition;

    @JsonProperty
    private String osMarketVersion;

    @JsonProperty
    private String osVersion;

    @JsonProperty
    private String osUpdate;

    @JsonProperty
    private String osToken1;

    @JsonProperty
    private String osToken2;

    @JsonProperty
    private String osToken3;

    @JsonProperty
    private String hwFullName;

    @JsonProperty
    private String hwManufacturer;

    @JsonProperty
    private String hwProduct;

    @JsonProperty
    private String hwModel;

    @JsonProperty
    private String hwToken1;

    @JsonProperty
    private String hwToken2;

    @JsonProperty
    private String hwToken3;
}
