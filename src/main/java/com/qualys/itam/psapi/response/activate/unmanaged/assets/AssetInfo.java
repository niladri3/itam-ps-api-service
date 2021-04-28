package com.qualys.itam.psapi.response.activate.unmanaged.assets;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.qualys.itam.psapi.model.RecentAddress;
import lombok.Data;

import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetInfo {
    @JsonIgnore
    Boolean isHostNamePresent;
    String assetUUID;
    List<RecentAddress> activeIps;
    RecentAddress mostRecentIp;
    Network defaultNetwork;

}
