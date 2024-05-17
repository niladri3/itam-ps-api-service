package com.qualys.itam.psapi.response;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.deserializer.TrafficVolumeDeserializer;
import lombok.Data;

import java.io.Serializable;

@JsonDeserialize(using = TrafficVolumeDeserializer.class)
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class TrafficVolumeEsResponse  implements Serializable {

    private Long startTime;
    private Long endDate;
    private Long cts;
    private Long stc;
}
