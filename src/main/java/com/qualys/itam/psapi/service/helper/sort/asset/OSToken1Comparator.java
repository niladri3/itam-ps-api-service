package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.model.elasticsearch.OSInfo;

/**
 * Created by shinge on 6/8/2018.
 */
public class OSToken1Comparator extends ITAMPSAssetSearchResultComparator {

    public OSToken1Comparator(String order) {
        super(order);
    }

    @Override
    public int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        OSInfo os1 = o1.getOperatingSystem();
        OSInfo os2 = o2.getOperatingSystem();
        int nullComparisonResult = compareForNull(os1, os2);
        if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
            String os1Token1 = os1.getToken1();
            String os2Token1 = os2.getToken1();
            nullComparisonResult = compareForNull(os1Token1, os2Token1);
            if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
                return os1Token1.compareTo(os2Token1);
            } else
                return nullComparisonResult;
        } else
            return nullComparisonResult;
    }
}
