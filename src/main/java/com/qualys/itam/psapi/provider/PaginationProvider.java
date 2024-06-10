package com.qualys.itam.psapi.provider;

import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.response.SourceDestinationAssetAggsResult;
import com.qualys.itam.psapi.response.groupBy.GroupByServerFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFamilyFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFinalResponse;
import com.qualys.itam.psapi.response.helper.GroupByFamily;
import com.qualys.itam.psapi.response.helper.GroupByServer;
import com.qualys.itam.psapi.response.helper.GroupByService;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public class PaginationProvider {

    public ListAPIResponse getPaginatedResultForListAPI(ListAPIResponse listAPIResponse, int pageNumber, int pageSize) {

        Integer offset = pageNumber * pageSize;
        Integer limit = offset + pageSize;
        ListAPIResponse result = new ListAPIResponse();
        int counter = offset;
        int listSize = listAPIResponse.getTrafficFlows().size();
        for (SourceDestinationAssetAggsResult res : listAPIResponse.getTrafficFlows()) {
            if (counter < limit && counter < listSize) {
                result.getTrafficFlows().add(listAPIResponse.getTrafficFlows().get(counter));
                counter++;
            } else {
                break;
            }
        }
        result.setPaginationCount(listAPIResponse.getTrafficFlows().size());
        return result;

    }

    public GroupByServerFinalResponse getPaginatedResultForGrpByServer(List<GroupByServer> groupByServers, int pageNumber, int pageSize) {
        Integer offset = pageNumber * pageSize;
        Integer limit = offset + pageSize;
        GroupByServerFinalResponse result = new GroupByServerFinalResponse();
        int counter = offset;
        int listSize = groupByServers.size();
        for (GroupByServer res : groupByServers) {
            if (counter < limit && counter < listSize) {
                result.getGroupByServerList().add(groupByServers.get(counter));
                counter++;
            } else {
                break;
            }
        }
        result.setPaginationCount(listSize);
        return result;

    }

    public GroupByServiceFinalResponse getPaginatedResultForGrpByService(List<GroupByService> groupByService, int pageNumber, int pageSize) {
        Integer offset = pageNumber * pageSize;
        Integer limit = offset + pageSize;
        GroupByServiceFinalResponse result = new GroupByServiceFinalResponse();
        int counter = offset;
        int listSize = groupByService.size();
        for (GroupByService res : groupByService) {
            if (counter < limit && counter < listSize) {
                result.getGroupByServiceList().add(groupByService.get(counter));
                counter++;
            } else {
                break;
            }
        }
        result.setPaginationCount(listSize);
        return result;

    }

    public GroupByServiceFamilyFinalResponse getPaginatedResultForGrpByFamily(List<GroupByFamily> groupByFamilies, int pageNumber, int pageSize) {
        Integer offset = pageNumber * pageSize;
        Integer limit = offset + pageSize;
        GroupByServiceFamilyFinalResponse result = new GroupByServiceFamilyFinalResponse();
        int counter = offset;
        int listSize = groupByFamilies.size();
        for (GroupByFamily res : groupByFamilies) {
            if (counter < limit && counter < listSize) {
                result.getGroupByFamilyList().add(groupByFamilies.get(counter));
                counter++;
            } else {
                break;
            }
        }
        result.setPaginationCount(listSize);

        return result;

    }

}
