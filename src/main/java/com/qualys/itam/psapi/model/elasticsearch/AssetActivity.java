package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class AssetActivity {

    @JsonProperty
    private String source;

    @JsonProperty
    private Long lastScannedDate;

    @JsonProperty
    private Long firstSeen;
}
