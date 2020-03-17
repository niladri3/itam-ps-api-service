package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

import java.util.Set;

/**
 * Created by shinge on 7/30/2019.
 */
@Data
@JsonDeserialize(using = TrafficDetailsDeserializer.class)
public class TrafficDetails {

    @JsonIgnore
    private String customerUUID;
    @JsonIgnore
    private String assetUUIDFrom;
    @JsonIgnore
    private String serverApplication;
    @JsonIgnore
    private String serviceFamily;
    @JsonIgnore
    private String detectedService;
    @JsonIgnore
    private String detectedServiceDesc;

    @JsonProperty("timestamp")
    private Long timestamp;

    @JsonProperty("port")
    private int serverPort;

    @JsonProperty("protocol")
    private String protocol;

    @JsonProperty("sourceAddress")
    private String ipAddressFrom;

    @JsonIgnore
    private String assetUUIDTo;

    @JsonProperty("destAddress")
    private String ipAddressTo;

    @JsonIgnore
    private String hostName;
    @JsonIgnore
    private String serverName;

    @JsonProperty("egress")
    private Long txBytes;

    @JsonIgnore
    private Long txPkts;

    @JsonProperty("ingress")
    private Long rxBytes;

    @JsonIgnore
    private Long rxPkts;

    @JsonProperty("isInventoryClient")
    private Boolean isInventoryClient;

    @JsonProperty("isInventoryServer")
    private Boolean isInventoryServer;

    @JsonProperty("clientLabels")
    private Set<String> clientLabels;

    @JsonProperty("serverLabels")
    private Set<String> serverLabels;

    private String assetStatus;

}
