package com.qualys.itam.psapi.response;

import lombok.Data;

import java.util.List;

@Data
public class ITAMGrpByResponse {

    private List<GenericGroupByIdResponseEntry> genericGroupByIdResponseEntries;
    private long totalCount;
    private long bucketCount;
}
