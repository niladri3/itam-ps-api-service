package com.qualys.itam.psapi.response;

import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import lombok.Data;

import java.util.List;

@Data
public class AssetDetailsForTrafficSummaryResponse {

    private String assetName;
    private String ipAddress;
    private String macAddress;
    private String hwCategory;
    private String osFullName;
    private String hwModel;
    private String lastLoggedOnUser;
    private Long lastSeen;
    private Boolean assetFoundFlag;
    private List<TagInfo> tagDetails;



}
