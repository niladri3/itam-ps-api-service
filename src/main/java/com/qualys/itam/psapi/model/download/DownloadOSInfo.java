package com.qualys.itam.psapi.model.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.elasticsearch.OSInfo;
import com.qualys.itam.psapi.model.elasticsearch.TaxonomyInfo;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class DownloadOSInfo extends OSInfo{

    @JsonProperty("taxonomy")
    private TaxonomyInfo taxonomy;

    @JsonProperty
    private String productFamily;
}
