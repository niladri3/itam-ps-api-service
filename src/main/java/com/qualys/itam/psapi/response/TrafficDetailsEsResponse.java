package com.qualys.itam.psapi.response;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.deserializer.TrafficDetailsDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@JsonDeserialize(using = TrafficDetailsDeserializer.class)
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class TrafficDetailsEsResponse implements Serializable {

    private Long startTime;
    private Long endDate;
    private String clientIp;
    private String clientMacAddress;
    private String clientManufacturer;
    private List<String> clientGatewayIp = new ArrayList<>();
    private List<String> clientLabels = new ArrayList<>();
    private List<String> clientAssetStatus = new ArrayList<>();
    private String serverIp;
    private Integer serverPort;
    private String serverMacAddress;
    private String serverManufacturer;
    private List<String> serverGatewayIp = new ArrayList<>();
    private List<String> serverLabels = new ArrayList<>();
    private List<String> serverAssetStatus = new ArrayList<>();
    private String protocol;
    private String service;
    private Integer connCount;
    private Long cts;
    private Long stc;

}
