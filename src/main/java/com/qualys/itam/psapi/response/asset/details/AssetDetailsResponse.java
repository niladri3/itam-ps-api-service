package com.qualys.itam.psapi.response.asset.details;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.model.elasticsearch.TagInfo;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetDetailsResponse {
    /*private String customerUUID;
    private String assetUUID = "";
    private String leId = "";
    private Set<Long> hwIds = new HashSet();
    private Set<Long> hwUnmappedIds = new HashSet();
    private Set<Long> osIds = new HashSet();
    private Set<Long> osUnmappedIds = new HashSet();
    private Set<Long> serviceIds = new HashSet();
    private Set<Long> serviceUnmappedIds = new HashSet();
    private Long unmappedId;
    private Long lastModifiedDate;
    private PSAsset asset;
    private Set<PSPort> openPorts;
    private Set<PSInterface> interfaces;
    private PSInventory inventory;
    private PSHardware hardware;
    private Set<PSHardware> probableHardwares;
    private PSOperatingSystem operatingSystem;
    private Set<PSOperatingSystem> probableOs;
    private Long firstSeen;
    private Long lastSeen;
    private Set<AssetStringAttribute> users;
    private Boolean isInventory;
    private Set<AssetMerge> assetMergeHistory;
    private Set<AssetMigrate> assetMigrateHistory;
    private Boolean isDeleted;
    private Boolean isVisible;
    private String lastModifiedBy;
    private Set<String> labels;
    private Set<Long> tagIds;
    private Long assetId;
    private Set<String> activatedIps;
    private Set<String> activatedForModules;*/

   private AssetDetails assetDetails;
    @JsonProperty("TagNames")
    private List<TagInfo> tag;
}
