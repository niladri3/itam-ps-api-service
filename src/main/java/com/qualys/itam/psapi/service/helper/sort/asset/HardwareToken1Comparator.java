package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.HardwareInfo;
import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;

/**
 * Created by shinge on 6/8/2018.
 */
public class HardwareToken1Comparator extends ITAMPSAssetSearchResultComparator {

    public HardwareToken1Comparator(String order) {
        super(order);
    }

    @Override
    protected int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        HardwareInfo hardwareInfo1 = o1.getHardware();
        HardwareInfo hardwareInfo2 = o2.getHardware();
        int nullComparisonResult = compareForNull(hardwareInfo1, hardwareInfo2);
        if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
            String hardwareInfo1Token1 = hardwareInfo1.getToken1();
            String hardwareInfo2Token1 = hardwareInfo2.getToken1();
            nullComparisonResult = compareForNull(hardwareInfo1Token1, hardwareInfo2Token1);
            if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
                return hardwareInfo1Token1.compareTo(hardwareInfo2Token1);
            } else
                return nullComparisonResult;
        } else
            return nullComparisonResult;
    }

}
