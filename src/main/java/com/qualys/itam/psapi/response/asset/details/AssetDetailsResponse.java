package com.qualys.itam.psapi.response.asset.details;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetDetailsResponse {
    private AssetDetails assetDetails;
    @JsonProperty("TagNames")
    private List<TagInfo> tag;
}
