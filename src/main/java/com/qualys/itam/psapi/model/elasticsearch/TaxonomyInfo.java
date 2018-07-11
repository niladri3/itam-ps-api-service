package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaxonomyInfo {

    private Long id;
    @JsonProperty("name")
    private String category;
    @JsonProperty("category1")
    private String level1;
    @JsonProperty("category2")
    private String level2;
}
