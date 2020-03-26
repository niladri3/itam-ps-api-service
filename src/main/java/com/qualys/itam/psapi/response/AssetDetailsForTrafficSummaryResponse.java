package com.qualys.itam.psapi.response;

import lombok.Data;

@Data
public class AssetDetailsForTrafficSummaryResponse {

    private String assetName;
    private String ipAddress;
    private String macAddress;
    private String hwCategory;
    private String hwModel;
    private String lastLoggedOnUser;
    private Long lastSeen;
    private Boolean assetFoundFlag;



}
