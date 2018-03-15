package com.qualys.itam.psapi.response;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import lombok.Data;

import java.util.List;

@Data
public class ITAMPSAssetSearchResponse {
    // TODO : Required?
    private long totalCount;
    private List<ITAMPSAssetSearchResult> itamPSAssetSearchResults;
}
