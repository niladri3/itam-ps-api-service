package com.qualys.itam.psapi.response.helper;

import lombok.Data;

@Data
public class GroupByFamily {
    private String serviceFamily;
    private Long stc;
    private Long cts;
    private Long total;
    private Long clientCount;
    private Long serverCount;
}
