package com.qualys.itam.psapi.response;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SourceDestinationAssetAggsResult {
    private String assetUUIDFrom;
    private String sourceAssetName;
    private String sourceAssetStatus;
    private String sourceOsCategory;
    private String sourceHwCategory;
    private String sourceIpAddress;
    private List<String> sourceLabels = new ArrayList<>();
    private Long stc;
    private Long cts;
    private Long txPkts;
    private Long rxPkts;
    private Long minTs;
    private Long maxTs;

    private String assetUUIDTo;
    private String destinationAssetName;
    private String destinationAssetStatus;
    private String destinationHwCategory;
    private String destinationOsCategory;
    private String destinationIpAddress;
    private List<String> DestinationLabels = new ArrayList<>();


}
