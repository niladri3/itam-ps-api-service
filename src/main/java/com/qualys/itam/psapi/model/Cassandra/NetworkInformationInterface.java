package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NetworkInformationInterface {
    @JsonProperty
    private String interfaceName;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private Set<String> ipv4Address;

    @JsonProperty
    private Set<String> ipv6Address;

    @JsonProperty
    private Set<String> gatewayIp;

    @JsonProperty
    private String dnsServer;

    @JsonProperty
    private Long inactiveTimestamp;

    @JsonProperty
    private boolean active;

    @JsonProperty
    private Set<String> releasedIpAddresses;

    @JsonProperty
    private String manufacturer;

    @JsonProperty
    private Long macIntroDate;


}
