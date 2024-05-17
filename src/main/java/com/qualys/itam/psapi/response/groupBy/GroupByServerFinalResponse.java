package com.qualys.itam.psapi.response.groupBy;

import com.qualys.itam.psapi.response.helper.GroupByServer;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GroupByServerFinalResponse {
    private Integer paginationCount;
    List<GroupByServer> groupByServerList = new ArrayList<>();
}
