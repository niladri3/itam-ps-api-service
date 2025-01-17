package com.qualys.itam.psapi.helper;

import com.qualys.itam.psapi.response.SourceDestinationAssetAggsResult;
import com.qualys.itam.psapi.util.Constants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Comparator;

@Slf4j
public class TrafficListComparator implements Comparator<SourceDestinationAssetAggsResult> {

    String OrderAsc = Constants.ASC;
    String orderDesc = Constants.DESC;
    String order;
    String sortName;

    public TrafficListComparator(String order, String sortName) {
        this.order = order;
        this.sortName = sortName;
    }

    @Override
    public int compare(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {
        try {

            if (sortName.contains(Constants.CLIENT_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                return sourceAssetNameComparisons(o1, o2);
            } else if (sortName.contains(Constants.SERVER_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                return destinationAssetNameComparisons(o1, o2);
            } else if (sortName.contains(Constants.START_TIME_STR)) {
                return minTimeComparison(o1, o2);
            } else {
                return maxTimeComparison(o1, o2);
            }
        } catch (Exception e) {
            log.error("Error occurred while sorting the data for list page, , Error Message: [{}] and Error is ", e.getMessage(), e);
        }
        return 0;
    }


    public int sourceAssetNameComparisons(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {
            if (StringUtils.isEmpty(o1.getSourceAssetName()) || StringUtils.isEmpty(o2.getSourceAssetName())) {
                return putNullElementAtLast(o1.getSourceAssetName(), o2.getSourceAssetName());
            }
            return o1.getSourceAssetName().compareTo(o2.getSourceAssetName());
        } else {
            if (StringUtils.isEmpty(o1.getSourceAssetName()) || StringUtils.isEmpty(o2.getSourceAssetName())) {
                return putNullElementAtLast(o1.getSourceAssetName(), o2.getSourceAssetName());
            }
            return o2.getSourceAssetName().compareTo(o1.getSourceAssetName());
        }

    }

    public int destinationAssetNameComparisons(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {
        if (order.contains(OrderAsc)) {
            if (StringUtils.isEmpty(o1.getDestinationAssetName()) || StringUtils.isEmpty(o2.getDestinationAssetName())) {
                return putNullElementAtLast(o1.getDestinationAssetName(), o2.getDestinationAssetName());
            }
            return o1.getDestinationAssetName().compareTo(o2.getDestinationAssetName());

        } else {
            if (StringUtils.isEmpty(o1.getDestinationAssetName()) || StringUtils.isEmpty(o2.getDestinationAssetName())) {
                return putNullElementAtLast(o1.getDestinationAssetName(), o2.getDestinationAssetName());
            }
            return o2.getDestinationAssetName().compareTo(o1.getDestinationAssetName());

        }
    }

    public int minTimeComparison(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {
            if (o1.getMinTs() == null || o2.getMinTs() == null) {
                return putNullElementAtLast(o1.getMinTs(), o2.getMinTs());
            }
            return o1.getMinTs().compareTo(o2.getMinTs());

        } else {
            if (o1.getMinTs() == null || o2.getMinTs() == null) {
                return putNullElementAtLast(o1.getMinTs(), o2.getMinTs());
            }
            return o2.getMinTs().compareTo(o1.getMinTs());
        }

    }

    public int maxTimeComparison(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {

            if (o1.getMaxTs() == null || o2.getMaxTs() == null) {
                return putNullElementAtLast(o1.getMaxTs(), o2.getMaxTs());
            }

            return o1.getMaxTs().compareTo(o2.getMaxTs());

        } else {

            if (o1.getMaxTs() == null || o2.getMaxTs() == null) {
                return putNullElementAtLast(o1.getMaxTs(), o2.getMaxTs());
            }
            return o2.getMaxTs().compareTo(o1.getMaxTs());
        }

    }

    public int putNullElementAtLast(Object o1, Object o2) {
        try {
            if ((o1 == null || o1.equals("")) && (o2 == null || o2.equals(""))) {
                return 0;
            }
            if (o1 == null || o1.equals("")) {
                return 1;
            }
            if (o2 == null || o2.equals("")) {
                return -1;
            }

        } catch (Exception e) {
            log.error("Exception occurred while putting the null at last for [{}] and [{}] is ", o1, o2, e);
        }
        return 0;
    }


}
