package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import lombok.Data;

import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class ITAMPSAssetDetailsAssetSummary {
    @JsonProperty
    private AssetSummaryHeaderSection headerSection;

    @JsonProperty
    private AssetSummaryIdentificationSection identificationSection;

    @JsonProperty
    private AssetSummaryActivitySection activitySection;

    @JsonProperty
    private List<TagInfo> tagInfos;
}
