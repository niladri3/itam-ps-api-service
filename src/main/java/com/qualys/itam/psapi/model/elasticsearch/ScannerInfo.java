package com.qualys.itam.psapi.model.elasticsearch;

import lombok.Data;

/**
 * Created by shinge on 7/19/2018.
 */
@Data
public class ScannerInfo {
    private String id;
    private String name;
    private String location;
    private Long firstSeen;
    private Long lastSeen;
    private String status;
}
