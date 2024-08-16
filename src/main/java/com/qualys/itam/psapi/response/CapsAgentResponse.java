package com.qualys.itam.psapi.response;

import lombok.Data;

import java.util.Date;

@Data
public class CapsAgentResponse {
    private String agentUuid;
    private String name;
    private String geographicalIP;
    private Long firstSeen;
    private Long lastSeen;
    private String macAddress;
    private String address;
    private String lastCheckedInDate;
    private String dnsSuffix;
}
