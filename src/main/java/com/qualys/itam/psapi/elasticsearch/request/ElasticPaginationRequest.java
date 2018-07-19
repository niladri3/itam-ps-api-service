package com.qualys.itam.psapi.elasticsearch.request;

import lombok.ToString;

@ToString
public class ElasticPaginationRequest {

    private String filter;
    private String sortParam;
    private int pageNumber = 0;
    private int pageSize = 10;
    private boolean needNestedTotalCount;

    public void setFilter(String filter) {
        this.filter = filter;
    }

    public String getFilter() {
        return filter;
    }

    public String getSortParam() {
        return sortParam;
    }

    public void setSortParam(String sortParam) {
        this.sortParam = sortParam;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public void setNeedNestedTotalCount(boolean needNestedTotalCount) {
        this.needNestedTotalCount = needNestedTotalCount;
    }
}
