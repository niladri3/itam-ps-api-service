package com.qualys.itam.psapi.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class TrafficGrpByResponse {

    private List<GenericGroupByIdResponseEntry> genericGroupByIdResponseEntries;
    private long totalCount;
    private long bucketCount;
}
