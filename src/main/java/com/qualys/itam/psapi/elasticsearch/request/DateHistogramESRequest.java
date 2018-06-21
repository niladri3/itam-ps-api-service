package com.qualys.itam.psapi.elasticsearch.request;

import com.qualys.itam.psapi.service.GroupBYOperation;
import lombok.Data;

import java.util.Map;

/**
 * Created by shinge on 6/18/2018.
 */
@Data
public class DateHistogramESRequest {
    private String filter;
    private String dateField;
    private Map<String, GroupBYOperation> aggFields;
    private boolean needNestedTotalCount;
    private Number limit;
    private String interval;
    private String sort;
}
