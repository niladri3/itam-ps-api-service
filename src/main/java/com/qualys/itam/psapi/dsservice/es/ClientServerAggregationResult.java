package com.qualys.itam.psapi.dsservice.es;

import lombok.Data;

/**
 * Created by shinge on 8/1/2019.
 */
@Data
public class ClientServerAggregationResult {
    private String assetUUIDFrom;
    private AssetDetails client;
    private String assetUUIDTo;
    private AssetDetails server;
    private String minTs;
    private String maxTs;
    private String ingress;
    private String egress;
    private Integer totalTraffic;

}
