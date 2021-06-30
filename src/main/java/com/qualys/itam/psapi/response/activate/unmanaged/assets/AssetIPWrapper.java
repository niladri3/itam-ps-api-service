package com.qualys.itam.psapi.response.activate.unmanaged.assets;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetIPWrapper {
    @JsonProperty
    String assetUUID;
    @JsonProperty
    List<String> ips;
}
