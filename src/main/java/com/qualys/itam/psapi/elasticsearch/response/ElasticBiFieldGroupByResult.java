package com.qualys.itam.psapi.elasticsearch.response;

import lombok.*;

import java.util.List;


@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@Data
public class ElasticBiFieldGroupByResult {
    private List<SubGroupByResponseEntry> count;

    private long totalCount = 0l;
    private long bucketCount;

    public static String COUNT = "count";
}
