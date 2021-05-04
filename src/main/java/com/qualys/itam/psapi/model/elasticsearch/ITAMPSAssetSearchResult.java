package com.qualys.itam.psapi.model.elasticsearch;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.response.AssetESResultDeserializer;
import lombok.*;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

@JsonDeserialize(using = AssetESResultDeserializer.class)
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ITAMPSAssetSearchResult implements Serializable {

    @JsonProperty
    private String assetUUID;

    @JsonProperty
    private String leid;

    @JsonProperty
    private PSAssetInfo asset;

    //@JsonProperty
    //private Service service;

    @JsonProperty
    private OSInfo operatingSystem;

    @JsonProperty
    private HardwareInfo hardware;

    @JsonProperty
    private String lastLogon;

    @JsonProperty
    private AssetActivity activity;

    @JsonProperty
    private List<TagInfo> tag;

    @JsonProperty("inventory")
    private InventoryInfo inventory;
    @JsonProperty
    private Set<String> activatedForModules;
    @JsonProperty
    private Set<String> activatedIps;

}

