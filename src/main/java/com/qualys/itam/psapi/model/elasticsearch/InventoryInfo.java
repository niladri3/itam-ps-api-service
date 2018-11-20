package com.qualys.itam.psapi.model.elasticsearch;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InventoryInfo {

    private String source;
    private Long created;
    private Long lastUpdated;
    private String scannerLastLocation;
}
