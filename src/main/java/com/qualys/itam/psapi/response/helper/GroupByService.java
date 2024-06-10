package com.qualys.itam.psapi.response.helper;

import lombok.Data;

@Data
public class GroupByService {


    private String detectedService;
    private String serviceFamily;
    private Long stc;
    private Long cts;
    private Long total;
    private Long clientCount;
    private Long serverCount;
 
}
