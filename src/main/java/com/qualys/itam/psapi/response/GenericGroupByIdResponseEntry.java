package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import lombok.*;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GenericGroupByIdResponseEntry {
    private long count;
    // TODO : Revisit
    private Object fields;
    private List<? extends Object> detailsList;
    private List<SubGroupByResponseEntry> subFields;
}




