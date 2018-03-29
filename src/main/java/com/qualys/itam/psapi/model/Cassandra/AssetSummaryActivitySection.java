package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class AssetSummaryActivitySection {
    @JsonProperty
    private String lastUserLogin;

    @JsonProperty
    private Long lastSystemBoot;

    @JsonProperty
    private Long createdOn;

    @JsonProperty
    private Long lastCheckedIn;

}
