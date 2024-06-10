package com.qualys.itam.psapi.helper;

import com.qualys.itam.psapi.response.SourceDestinationAssetAggsResult;
import com.qualys.itam.psapi.util.Constants;
import lombok.extern.slf4j.Slf4j;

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

            if (sortName.contains(Constants.START_TIME_STR)) {
                return minTimeComparision(o1, o2);
            } else if (sortName.contains(Constants.END_TIME_STR)) {
                return maxTimeComparision(o1, o2);
            } else if (sortName.contains(Constants.CLIENT_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                return sourceAssetNameComparisions(o1, o2);
            } else if (sortName.contains(Constants.SERVER_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                return destinationAssetNameComparisions(o1, o2);
            }
        } catch (Exception e) {
            log.error("Error occurred while sorting the data for list page, error is ", e);
        }
        return 0;
    }


    public int sourceAssetNameComparisions(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {
        try {
            if (order.contains(OrderAsc)) {
                if (o1.getSourceAssetName() == null || o2.getSourceAssetName() == null || o2.getSourceAssetName().equals("") || o1.getSourceAssetName().equals("")) {
                    return putNullElementAtLast(o1.getSourceAssetName(), o2.getSourceAssetName());
                }
                return o1.getSourceAssetName().compareTo(o2.getSourceAssetName());
            } else if (order.contains(orderDesc)) {
                if (o1.getSourceAssetName() == null || o2.getSourceAssetName() == null || o2.getSourceAssetName().equals("")) {
                    return putNullElementAtLast(o1.getSourceAssetName(), o2.getSourceAssetName());
                }
                return o2.getSourceAssetName().compareTo(o1.getSourceAssetName());
            }
        } catch (Exception e) {
            log.error("Exception occurred while sorting based on client asset name is ", e);
        }

        return 0;
    }

    public int destinationAssetNameComparisions(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {
            if (o1.getDestinationAssetName() == null || o2.getDestinationAssetName() == null || o2.getDestinationAssetName().equals("") || o1.getDestinationAssetName().equals("")) {
                return putNullElementAtLast(o1.getDestinationAssetName(), o2.getDestinationAssetName());
            }
            return o1.getDestinationAssetName().compareTo(o2.getDestinationAssetName());

        } else if (order.contains(orderDesc)) {
            if (o1.getDestinationAssetName() == null || o2.getDestinationAssetName() == null || o2.getDestinationAssetName().equals("")) {
                return putNullElementAtLast(o1.getDestinationAssetName(), o2.getDestinationAssetName());
            }
            return o2.getDestinationAssetName().compareTo(o1.getDestinationAssetName());

        }

        return 0;
    }

    public int minTimeComparision(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {
            if (o1.getMinTs() == null || o2.getMinTs() == null || o2.getMinTs().equals("")) {
                putNullElementAtLast(o1.getMinTs(), o2.getMinTs());

            }
            if (o1.getMinTs() > o2.getMinTs()) {
                return 1;
            } else if (o1.getMinTs() == o2.getMinTs()) {
                return 0;
            } else {
                return -1;
            }

        } else if (order.contains(orderDesc)) {

            if (o1.getMinTs() == null || o2.getMinTs() == null || o2.getMinTs().equals("")) {
                putNullElementAtLast(o1.getMinTs(), o2.getMinTs());
            }

            if (o1.getMinTs() < o2.getMinTs()) {
                return 1;
            } else if (o1.getMinTs() == o2.getMinTs()) {
                return 0;
            } else {
                return -1;
            }

        }

        return 0;

    }

    public int maxTimeComparision(SourceDestinationAssetAggsResult o1, SourceDestinationAssetAggsResult o2) {

        if (order.contains(OrderAsc)) {

            if (o1.getMaxTs() == null || o2.getMaxTs() == null || o2.getMaxTs().equals("")) {
                putNullElementAtLast(o1.getMaxTs(), o2.getMaxTs());
            }

            if (o1.getMaxTs() > o2.getMaxTs()) {
                return 1;
            } else if (o1.getMaxTs() == o2.getMaxTs()) {
                return 0;
            } else {
                return -1;
            }

        } else if (order.contains(orderDesc)) {

            if (o1.getMaxTs() == null || o2.getMaxTs() == null || o2.getMaxTs().equals("")) {
                putNullElementAtLast(o1.getMaxTs(), o2.getMaxTs());
            }

            if (o1.getMaxTs() < o2.getMaxTs()) {
                return 1;
            } else if (o1.getMaxTs() == o2.getMaxTs()) {
                return 0;
            } else {
                return -1;
            }


        }

        return 0;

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
