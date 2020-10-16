package com.qualys.itam.psapi.model.elasticsearch;

import com.qualys.itam.psapi.elasticsearch.response.IpAddressHistory;
import com.qualys.itam.psapi.service.Constants;
import lombok.Data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Created by shinge on 7/19/2018.
 */
@Data
public class ScannerInfo {
    private String id;
    private String name;
    private String location;
    private Long firstSeen;
    private Long lastSeen;
    private String status;
    private String macAddress;
    private String address;
    private List<IpAddressHistory> ipAddressHistoryList = new ArrayList<>();


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        ScannerInfo that = (ScannerInfo) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), id);
    }

    public static class ScannerLastSeenComparator implements Comparator<ScannerInfo> {

        @Override
        public int compare(ScannerInfo o1, ScannerInfo o2) {
            if (o1 == null) {
                return (o2 == null) ? 0 : 1;
            } else if (o2 == null) {
                return -1;
            } else if (o1 == null && o2 == null){
                return 0;
            } else {
                return o1.getLastSeen().compareTo(o2.getLastSeen());
            }
        }
    }
}
