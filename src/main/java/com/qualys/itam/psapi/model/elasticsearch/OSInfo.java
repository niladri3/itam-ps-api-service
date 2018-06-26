package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import info.archinnov.achilles.annotations.JSON;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class OSInfo {
    @JsonProperty
    private String fullName;

    @JsonProperty
    private String osProductName;

    @JsonProperty
    private String osCategory1;

    @JsonProperty
    private String osCategory2;

    @JsonProperty
    private String osEdition;

    @JsonProperty
    private String osMarketVersion;

    @JsonProperty
    private String osVersion;

    @JsonProperty
    private String osUpdate;

    @JsonProperty
    private String osConfidenceLevel;

    @JsonProperty
    private Double osConfidencePercentage;

    @JsonProperty
    private String token1;

    @JsonProperty
    private String token2;

    @JsonProperty
    private String token3;
}
