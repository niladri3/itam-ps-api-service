package com.qualys.itam.psapi.model.Cassandra;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class SystemInformationOSSpecSection {
    @JsonProperty
    private String osCategory;

    @JsonProperty
    private String osPublisher;

    @JsonProperty
    private String osName;

    @JsonProperty
    private String osUpdate;

    @JsonProperty
    private String confidenceLevel;

    @JsonProperty
    private Double confidencePercentage;

    @JsonProperty
    private String osFullName;

    @JsonProperty
    private String osToken1;

    @JsonProperty
    private String osToken2;

    @JsonProperty
    private String osToken3;
}
