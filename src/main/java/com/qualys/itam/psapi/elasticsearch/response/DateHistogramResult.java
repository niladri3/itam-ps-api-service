package com.qualys.itam.psapi.elasticsearch.response;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by shinge on 6/15/2018.
 */
@Data
@NoArgsConstructor
public class DateHistogramResult {

    public DateHistogramResult(Long timeStamp, Double value) {
        this.timeStamp = timeStamp;
        this.value = value;
    }

    private Long timeStamp;
    private Double value;
}
