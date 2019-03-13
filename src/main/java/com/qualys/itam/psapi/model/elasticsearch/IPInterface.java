package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;
import java.util.Set;


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IPInterface {

    @JsonProperty
    private String hostname;

    /*@JsonProperty
    private String addressIpV4;

    @JsonProperty
    private String addressIpV6;*/

    @JsonProperty(value = "address")
    private Set<String> ipAddresses;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private Long inactiveTimestamp;

    @JsonProperty
    private boolean active;

    @JsonProperty
    private Set<String> releasedIpAddresses;

}
