package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.model.elasticsearch.PSAssetInfo;

/**
 * Created by shinge on 6/8/2018.
 */

public class AssetNameComparator extends ITAMPSAssetSearchResultComparator {

    public AssetNameComparator(String order) {
        super(order);
    }

    @Override
    protected int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        PSAssetInfo assetInfo1 = o1.getAsset();
        PSAssetInfo assetInfo2 = o2.getAsset();
        int nullComparisonResult = compareForNull(assetInfo1, assetInfo2);
        if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
            String name1 = assetInfo1.getName();
            String name2 = assetInfo2.getName();
            nullComparisonResult = compareForNull(name1, name2);
            if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
                return name1.compareTo(name2);
            } else
                return nullComparisonResult;
        } else
            return nullComparisonResult;
    }
}
