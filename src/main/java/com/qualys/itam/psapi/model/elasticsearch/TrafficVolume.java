package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Created by shinge on 7/19/2018.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TrafficVolume {

    private long timestamp;
    private Long txBytes;
    private Long rxBytes;
}
