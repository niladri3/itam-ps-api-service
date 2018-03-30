package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsAssetSummary;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsNetworkInformation;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsOpenPorts;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailsSystemInformation;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ITAMPSAssetDetailsResponse {

    @JsonProperty
    private ITAMPSAssetDetailsAssetSummary psAssetSummary;

    @JsonProperty
    private ITAMPSAssetDetailsSystemInformation psAssetSystemInformation;

    @JsonProperty
    private ITAMPSAssetDetailsNetworkInformation psAssetNetworkInformation;

    @JsonProperty
    private ITAMPSAssetDetailsOpenPorts psAssetOpenPortsInformation;

}
