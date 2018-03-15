package com.qualys.itam.psapi.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class GenericGroupByIdResponseEntry {
    private long count;
    // TODO : Revisit
    private Object fields;
}




