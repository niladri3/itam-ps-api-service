package com.qualys.itam.psapi.response;


import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ListAPIResponse {

    private Integer paginationCount;
    List<SourceDestinationAssetAggsResult> trafficFlows = new ArrayList<>();
}
