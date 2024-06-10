package com.qualys.itam.psapi.request;

import lombok.Data;

@Data
public class ElasticSearchRequest {

    private String groupBy;
    private String filter;
    private String sortParam;
    private int pageNumber;
    private int pageSize;
}
