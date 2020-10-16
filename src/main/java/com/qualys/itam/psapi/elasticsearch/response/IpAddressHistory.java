package com.qualys.itam.psapi.elasticsearch.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class IpAddressHistory {
    private String ipAddress;
    private Set<String> gatewayIp = new HashSet<>();
    private Long firstSeen;
    private Long lastSeen;

}
