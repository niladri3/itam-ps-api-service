package com.qualys.itam.psapi.response;

import com.qualys.itam.psapi.model.elasticsearch.ScannerInfo;
import lombok.Data;

import java.util.List;

/**
 * Created by shinge on 12/13/2018.
 */
@Data
public class PassiveScannerListResponseEntry {

    private ScannerInfo scannerInfo;
    private List<ScannerInfo> scannerHistory;
}
