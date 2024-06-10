package com.qualys.itam.psapi.response.helper;

import lombok.Data;

@Data
public class GroupByServer {
    private String serverAssetUUID;
    private String assetName;
    private String ipAddress;
    private String assetStatus;
    private String hwCategory;
    private String osCategory;
    private Long Internal;
    private Long External;
    private Long startTime;
    private Long endDate;
    private Long stc;
    private Long cts;
    private Long totalVolume;
    private Long stcPackets;
    private Long ctsPackets;



}
