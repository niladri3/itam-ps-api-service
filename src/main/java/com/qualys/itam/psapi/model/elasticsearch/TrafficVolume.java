package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.qualys.itam.psapi.response.TrafficVolumeSerializer;
import lombok.Data;

/**
 * Created by shinge on 7/19/2018.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonSerialize(using = TrafficVolumeSerializer.class)
public class TrafficVolume {
    private long startTime;
    private Long txBytes;
    private Long rxBytes;
}
