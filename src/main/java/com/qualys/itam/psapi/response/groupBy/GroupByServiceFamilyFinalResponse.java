package com.qualys.itam.psapi.response.groupBy;

import com.qualys.itam.psapi.response.helper.GroupByFamily;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GroupByServiceFamilyFinalResponse {
    private Integer paginationCount;
    List<GroupByFamily> groupByFamilyList = new ArrayList<>();
}
