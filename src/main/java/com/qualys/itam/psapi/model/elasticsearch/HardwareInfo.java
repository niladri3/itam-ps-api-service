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
public class HardwareInfo {
    @JsonProperty
    private String fullName;

    @JsonProperty
    private String hwProductName;

    @JsonProperty
    private String hwProductModel;

    @JsonProperty
    private String hwCategory1;

    @JsonProperty
    private String hwCategory2;

    @JsonProperty
    private String manufacturer;

    @JsonProperty
    private String hwConfidenceLevel;

    @JsonProperty
    private Double hwConfidencePercentage;

    protected LifeCycle lifeCycle;

    @JsonProperty
    private String token1;

    @JsonProperty
    private String token2;

    @JsonProperty
    private String token3;

    @Data
    public static class LifeCycle {
        private Long gaDate;
        private String stage;
    }
}
