package com.qualys.itam.psapi.elasticsearch.response;

import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import lombok.*;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@Data
public class ElasticTriFieldGroupByResult {

    private List<GenericGroupByIdResponseEntry> count;


}
