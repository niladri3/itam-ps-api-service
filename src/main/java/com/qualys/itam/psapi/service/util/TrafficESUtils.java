package com.qualys.itam.psapi.service.util;

import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.util.APIUtils;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by shinge on 6/13/2018.
 */
public class TrafficESUtils {

    @Value("${elasticsearch.traffic.index.name.prefix:itam-ps-traffic}")
    private static String esTrafficIndexNamePrefix = "itam-ps-traffic";

    public static List<String> getIndexNamesForTSRange(String startTs, String endTs) {
        String startDateString = APIUtils.formatDateFromLong(startTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
        String endDateString = APIUtils.formatDateFromLong(endTs, Constants.ES_TRAFFIC_INDEX_NAME_DATE_PATTERN);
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
}
