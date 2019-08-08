package com.qualys.itam.psapi.model.elasticsearch;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class PSAssetInfo {

    @JsonProperty
    private String name;

    @JsonProperty
    private String hostName;

    @JsonProperty
    private List<IPInterface> ipInterfaces;
}
