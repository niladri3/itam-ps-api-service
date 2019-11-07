package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import info.archinnov.achilles.annotations.JSON;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class TagInfo {
    @JsonProperty
    private long tagId;

    @JsonProperty
    private String tagName;

    /*@JsonProperty
    private String tagColorCode;*/

    @JsonProperty
    private Long foregroundColor;

    @JsonProperty
    private Long backgroundColor;
}
