package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IPInterface {

    @JsonProperty
    private String hostname;

    @JsonProperty
    private String addressIpV4;

    @JsonProperty
    private String addressIpV6;

    @JsonProperty
    private String macAddress;

}
