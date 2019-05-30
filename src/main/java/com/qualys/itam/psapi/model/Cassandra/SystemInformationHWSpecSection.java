package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class SystemInformationHWSpecSection {
    @JsonProperty
    private String hwCategory;

    @JsonProperty
    private String hwManufacturer;

    @JsonProperty
    private String hwProduct;

    @JsonProperty
    private String hwModel;

    @JsonProperty
    private String confidenceLevel;

    @JsonProperty
    private Double confidencePercentage;

    @JsonProperty
    private String hwFullName;

    @JsonProperty
    private String hwToken1;

    @JsonProperty
    private String hwToken2;

    @JsonProperty
    private String hwToken3;


}
