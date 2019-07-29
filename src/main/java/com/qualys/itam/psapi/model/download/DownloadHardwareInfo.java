package com.qualys.itam.psapi.model.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.elasticsearch.HardwareInfo;
import com.qualys.itam.psapi.model.elasticsearch.TaxonomyInfo;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class DownloadHardwareInfo extends HardwareInfo {

    @JsonProperty("taxonomy")
    private TaxonomyInfo taxonomy;

    @JsonProperty
    private String productFamily;
}
