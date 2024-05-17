package com.qualys.itam.psapi.response;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TrafficDetailsFinalResponse {
    private Long paginationCount;
    List<TrafficDetailsEsResponse> trafficDetails = new ArrayList<>();
}
