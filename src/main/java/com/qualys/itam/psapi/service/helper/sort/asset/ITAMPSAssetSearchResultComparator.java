package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.model.elasticsearch.ITAMPSAssetSearchResult;
import com.qualys.itam.psapi.service.Constants;
import lombok.Getter;
import lombok.Setter;

import java.util.Comparator;

/**
 * Created by shinge on 6/8/2018.
 * Comparator class to compare the objects of ITAMAssetSearchResult based on various fields.
 */
public abstract class ITAMPSAssetSearchResultComparator implements Comparator<ITAMPSAssetSearchResult> {

    @Getter
    @Setter
    protected String order;
    protected static final int CONTINUE_COMPARISON_INDICATOR = 10;

    private ITAMPSAssetSearchResultComparator comparator;

    public ITAMPSAssetSearchResultComparator(String order) {
        this.order = order;
    }


    @Override
    public int compare(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2) {
        int nullComparisonResult = compareForNull(o1, o2);
        if (Constants.ASC.equalsIgnoreCase(order)) {
            if (nullComparisonResult == CONTINUE_COMPARISON_INDICATOR) {
                return this.compareActual(o1, o2);
            }
        } else {
            if (nullComparisonResult == CONTINUE_COMPARISON_INDICATOR)
                return this.compareActual(o2, o1);
        }
        return nullComparisonResult;
    }

    protected abstract int compareActual(ITAMPSAssetSearchResult o1, ITAMPSAssetSearchResult o2);

    protected int compareForNull(Object o1, Object o2) {
        boolean asc = Constants.ASC.equalsIgnoreCase(order);
        if (o1 == null) {
            return (o2 == null) ? 0 : (asc ? -1 : 1);
        } else if (o2 == null) {
            return asc ? 1 : -1;
        } else {
            return CONTINUE_COMPARISON_INDICATOR;
        }
    }
}
