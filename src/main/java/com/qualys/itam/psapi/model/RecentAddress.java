package com.qualys.itam.psapi.model;

import com.qualys.itam.ps.common.schema.datastax.udts.AddressTuple;
import lombok.Data;

@Data
public class RecentAddress  implements Comparable<RecentAddress> {
    String address;
    String sensorName;
    String sensorLocation;
    Long lastseen;
    @Override
    public int compareTo(RecentAddress o) {
        return o.getLastseen().compareTo(this.getLastseen());
    }
}
