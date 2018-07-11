package com.qualys.itam.psapi.model.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.elasticsearch.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DownloadAssetResponse {

    @JsonProperty("asset")
    private PSAssetInfo asset;
    @JsonProperty("hardware")
    private HardwareInfo hardware;
    @JsonProperty("operatingSystem")
    private OSInfo operatingSystem;
    @JsonProperty("lastLoggedOnUser")
    private String lastLoggedOnUser;
    @JsonProperty("inventory")
    private InventoryInfo inventory;
    @JsonProperty("activity")
    private AssetActivity activity;
    @JsonProperty("scannerApplianceId")
    private String leid;
    //@JsonProperty("tag")
    //private List<TagInfo> tag;
}
