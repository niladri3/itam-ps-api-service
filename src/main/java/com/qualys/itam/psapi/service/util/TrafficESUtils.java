package com.qualys.itam.psapi.service.util;

import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.util.APIUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by shinge on 6/13/2018.
 */
@Component
@Deprecated //Deprecated since a parallel class for Traffic V2 is added.
public class TrafficESUtils {


    @Value("${elasticsearch.traffic.index.prefix:itam-ps-traffic}")
    private static String esTrafficIndexNamePrefix = "itam-ps-traffic";

    @Autowired
    private PSCustomerIndexProvider psCustomerIndexProvider;

    public List<String> getIndexNamesForTSRange(String customerUUID, String startTs, String endTs) {
        String startDateString = APIUtils.formatDateFromLong(startTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
        String endDateString = APIUtils.formatDateFromLong(endTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
        String esTrafficIndexNamePrefix = psCustomerIndexProvider.getCustomerTrafficIndexName(customerUUID);
        String trafficNamePrefix = esTrafficIndexNamePrefix + Constants.HYPHEN;

        List<String> indices = new ArrayList<>();
        LocalDate startDate = LocalDate.parse(startDateString);
        LocalDate endDate = LocalDate.parse(endDateString);
        indices.add(trafficNamePrefix + startDate.toString());
        while (startDate.isBefore(endDate)) {
            startDate = startDate.plusDays(1);
            indices.add(trafficNamePrefix + startDate.toString());
        }
        indices.add(trafficNamePrefix + endDate.toString());

        return indices;

    }

    public static String buildSearchFilter(String customerUUID, List<String> assetUUIDs, String filterQuery, String startTs, String endTs) {
        String timeStampFilter = buildTimestampFilter(startTs, endTs);
        StringBuilder modifiedQueryBuilder = new StringBuilder(timeStampFilter);


        String assetAndCustomerFilter = "customerUUID:`" + customerUUID + "` " + " AND assetUUIDFrom : " + assetUUIDs + "";
        if (!StringUtils.isEmpty(filterQuery)) {
            modifiedQueryBuilder.append(" AND ").append(filterQuery).append(" AND ").append(assetAndCustomerFilter);
        } else {
            modifiedQueryBuilder.append(" AND ").append(assetAndCustomerFilter);
        }
        return modifiedQueryBuilder.toString();
    }

    /**
     * TODO : Use formatted dates.
     * @param startTs
     * @param endTs
     * @return
     */
    private static String buildTimestampFilter(String startTs, String endTs) {
        String formattedStartDate = "\"" + APIUtils.formatDateFromLong(startTs, Constants.ES_FIELD_DATE_PATTERN) + "\"";
        String formattedEndDate = "\"" + APIUtils.formatDateFromLong(endTs, Constants.ES_FIELD_DATE_PATTERN) + "\"";
        String timeStampFilter = "";
        if (!StringUtils.isEmpty(formattedStartDate) && !StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = " timestamp: [" + formattedStartDate + ".." + formattedEndDate + "]";
        } else if (!StringUtils.isEmpty(formattedStartDate) && StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = " timestamp >=" + formattedStartDate;
        } else if (StringUtils.isEmpty(formattedStartDate) && !StringUtils.isEmpty(formattedEndDate)) {
            timeStampFilter = " timestamp <=" + formattedEndDate;
        }
        return timeStampFilter;
    }

    public static String buildSummaryTableExpandedRowsQuery(String inputFilter, String customerUUID, List<String> assetUUIDs, String application, String serviceFamily, String detectedService, String trafficAs, String startTs, String endTs) {
        String query = null;

        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("customerUUID :`").append(customerUUID).append("`");
        queryBuilder.append(" AND assetUUIDFrom : ").append(assetUUIDs).append(" ");
        if(!StringUtils.isEmpty(application)) {
            queryBuilder.append(" AND serverApplication :`").append(application).append("`");
        }

        if(!StringUtils.isEmpty(serviceFamily)) {
            queryBuilder.append(" AND serviceFamily :`").append(serviceFamily).append("`");
        }
        if(!StringUtils.isEmpty(detectedService)) {
            queryBuilder.append(" AND detectedService :`").append(detectedService).append("`");
        }

        if(!StringUtils.isEmpty(trafficAs)) {
            queryBuilder.append(" AND trafficAs :`").append(trafficAs).append("`");
        }
        if (!StringUtils.isEmpty(inputFilter)) {
            queryBuilder.append(" AND ").append(inputFilter);
        }
        queryBuilder.append(" AND ").append(buildTimestampFilter(startTs, endTs));
        query = queryBuilder.toString();

        return query;
    }
}
