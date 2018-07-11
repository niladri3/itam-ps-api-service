package com.qualys.itam.psapi.model.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.qualys.itam.psapi.model.elasticsearch.PSAssetInfo;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class DownloadAssetInfo extends PSAssetInfo {
    private String uuid;

    private String id;

    private String netbiosName;

    private Long cpuCount;

    private Long totalMemory;

    private String timezone;

    private Long lastBoot;
}
