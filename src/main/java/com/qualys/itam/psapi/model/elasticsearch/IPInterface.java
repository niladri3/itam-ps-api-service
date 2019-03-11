package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Set;


@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IPInterface {

    @JsonProperty
    private String hostname;

    /*@JsonProperty
    private String addressIpV4;

    @JsonProperty
    private String addressIpV6;*/

    @JsonProperty
    private Set<String> ipAddresses;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private Long inactiveTimestamp;

    @JsonProperty
    private boolean isActive;

    @JsonProperty
    private Set<String> releasedIpAddresses;


}
