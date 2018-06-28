package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;

/**
 * Created by shinge on 6/8/2018.
 */
public class LastLoginUserComparator extends ITAMPSAssetSearchResultComparator {

    public LastLoginUserComparator(String order) {
        super(order);
    }

    @Override
    protected int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        String lastLogon1 = o1.getLastLogon();
        String lastLogon2 = o2.getLastLogon();
        int nullComparisonResult = compareForNull(lastLogon1, lastLogon2);
        if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
            return lastLogon1.compareTo(lastLogon2);
        } else
            return nullComparisonResult;
    }
}
