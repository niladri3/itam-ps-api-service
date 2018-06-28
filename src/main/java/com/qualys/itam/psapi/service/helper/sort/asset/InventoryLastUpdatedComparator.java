package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.model.elasticsearch.InventoryInfo;

/**
 * Created by shinge on 6/8/2018.
 */

public class InventoryLastUpdatedComparator extends ITAMPSAssetSearchResultComparator {

    public InventoryLastUpdatedComparator(String order) {
        super(order);
    }

    @Override
    public int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        InventoryInfo inventoryInfo1 = o1.getInventory();
        InventoryInfo inventoryInfo2 = o2.getInventory();
        int nullComparisonResult = compareForNull(inventoryInfo1, inventoryInfo2);
        if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
            Long lastUpdated1 = inventoryInfo1.getLastUpdated();
            Long lastUpdated2 = inventoryInfo2.getLastUpdated();
            nullComparisonResult = compareForNull(lastUpdated1, lastUpdated2);
            if (CONTINUE_COMPARISON_INDICATOR == nullComparisonResult) {
                return lastUpdated1.compareTo(lastUpdated2);
            } else
                return nullComparisonResult;
        } else
            return nullComparisonResult;

    }
}
