package com.qualys.itam.psapi.response;


import lombok.Data;

@Data
public class FamilyTotalBytesGrpByResponse {

    private String serviceFamily;
    private Long count;
    private Long totalBytes;

}
