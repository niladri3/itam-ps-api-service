package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailAssetSummary;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailNetworkInformation;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailOpenPorts;
import com.qualys.itam.psapi.model.Cassandra.ITAMPSAssetDetailSystemInformation;
import lombok.*;

import java.io.Serializable;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ITAMPSAssetDetailsResponse {

    @JsonProperty
    private ITAMPSAssetDetailAssetSummary psAssetSummary;

    @JsonProperty
    private ITAMPSAssetDetailSystemInformation psAssetSystemInformation;

    @JsonProperty
    private ITAMPSAssetDetailNetworkInformation psAssetNetworkInformation;

    @JsonProperty
    private ITAMPSAssetDetailOpenPorts psAssetOpenPortsInformation;

}
