package com.qualys.itam.psapi.response.download;

import com.qualys.itam.psapi.model.download.DownloadAssetResponse;
import lombok.Data;

import java.util.List;

@Data
public class ITAMPSAssetDownloadResponse {
    private long totalCount;
    private List<DownloadAssetResponse> allAssetInfoList;
    private List<ITAMPSAssetDownloadResponse> itamAssetDownloadResponse;
}
