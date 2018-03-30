package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class ITAMPSAssetDetailsAssetSummary {
    @JsonProperty
    private AssetSummaryHeaderSection headerSection;

    @JsonProperty
    private AssetSummaryIdentificationSection identificationSection;

    @JsonProperty
    private AssetSummaryActivitySection activitySection;
}
