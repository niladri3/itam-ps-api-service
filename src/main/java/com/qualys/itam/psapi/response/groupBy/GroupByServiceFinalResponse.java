package com.qualys.itam.psapi.response.groupBy;

import com.qualys.itam.psapi.response.helper.GroupByService;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GroupByServiceFinalResponse {
    private Integer paginationCount;
    private List<GroupByService> groupByServiceList = new ArrayList<>();
}
