package com.qualys.itam.psapi.model.Cassandra;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.elasticsearch.response.IpAddressHistory;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NetworkInformationInterface {
    @JsonProperty
    private String interfaceName;

    @JsonProperty
    private String macAddress;

    @JsonProperty
    private String scannerName;

//    @JsonProperty
//    @Deprecated
//    private Set<String> ipv4Address;
//
//    @Deprecated
//    @JsonProperty
//    private Set<String> ipv6Address;

    @JsonProperty
    private Set<String> gatewayIp = new HashSet<>();

    @JsonProperty
    private Set<String> dnsServer = new HashSet<>();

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

    @JsonProperty
    private String ipv4Address;

    @JsonProperty
    private String ipv6Address;

    @JsonProperty
    private Long lastSeen;

    @JsonProperty
    private List<IpAddressHistory> ipAddressHistoryList = new ArrayList<>();


}
