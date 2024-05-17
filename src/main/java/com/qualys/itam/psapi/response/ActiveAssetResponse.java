package com.qualys.itam.psapi.response;

import lombok.Data;

@Data
public class ActiveAssetResponse {
    private String activeAsset;
    private Boolean assetFoundFlag;
}
