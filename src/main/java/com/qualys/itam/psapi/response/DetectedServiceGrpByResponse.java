package com.qualys.itam.psapi.response;

import lombok.Data;

@Data
public class DetectedServiceGrpByResponse {

    private String serviceName;
    private Long count;
    private Long totalBytes;

}
