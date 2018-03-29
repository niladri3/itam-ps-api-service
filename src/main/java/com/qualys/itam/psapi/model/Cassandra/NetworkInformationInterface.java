package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NetworkInformationInterface {
    @JsonProperty
    private String interfaceName;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private String ipv4Address;

    @JsonProperty
    private String ipv6Address;

    @JsonProperty
    private String defaultGateway;

    @JsonProperty
    private String dnsServer;
}
