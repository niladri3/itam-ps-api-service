package com.qualys.itam.psapi.service.helper.sort.asset;

import com.qualys.itam.psapi.elasticsearch.response.IpAddressHistory;

import java.util.Comparator;

public class IpAddressHistoryLastSeenComparator  implements Comparator<IpAddressHistory> {
    @Override
    public int compare(IpAddressHistory o1, IpAddressHistory o2) {
        return o2.getLastSeen().compareTo(o1.getLastSeen());
    }
}
