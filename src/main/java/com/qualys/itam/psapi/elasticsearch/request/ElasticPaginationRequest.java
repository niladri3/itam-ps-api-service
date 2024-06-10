package com.qualys.itam.psapi.elasticsearch.request;

import lombok.Data;
import lombok.ToString;

@ToString
@Data
public class ElasticPaginationRequest {

    private String filter;
    private String sortParam;
    private int pageNumber = 0;
    private int pageSize = 10;
    private boolean needNestedTotalCount;
}
