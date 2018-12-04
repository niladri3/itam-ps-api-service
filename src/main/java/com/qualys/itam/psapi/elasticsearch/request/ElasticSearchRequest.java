package com.qualys.itam.psapi.elasticsearch.request;

import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.elasticsearch.ElasticConstants;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

public class ElasticSearchRequest {
    private String filter;
    private List<String> groupByList;
    @Getter
    @Setter
    private List<GroupByQuery> groupByQueryList;
    private String sort;
    /**
     * Field is used to hold the number of groupby buckets required.
     */
    private Number limit = ElasticConstants.DEFAULT_LIMIT;
    private String interval;
    private boolean needNestedTotalCount;
    @Setter
    @Getter
    private boolean bucketCountRequired;

    public String getFilter() {
        return filter;
    }

    /**
     * Set filter
     * @param filter Filter string
     */
    public void setFilter(String filter) {
        this.filter = filter;
    }

    public List<String> getGroupByList() {
        return groupByList;
    }

    /**
     * Set groupBy fields
     * @param groupByList List of groupBy fields
     */
    public void setGroupByList(List<String> groupByList) {
        this.groupByList = groupByList;
    }

    public String getSort() {
        return sort;
    }

    /**
     * Set sort fields
     * @param sort Field names to sort result e.g. "{\"Field_Name\": {\"order\": \"asc\"}}"
     */
    public void setSort(String sort) {
        this.sort = sort;
    }

    public Number getLimit() {
        return limit;
    }

    /**
     * Number of records to be returned
     * @param limit Limit number of rows to be returned
     */
    public void setLimit(Number limit) {
        this.limit = limit;
    }

    public String getInterval() {
        return interval;
    }

    /**
     * Time interval
     * @param interval Time interval e.g. 5s, 5m, 5h, 5d, 5w, 5M, 5q, 5y
     */
    public void setInterval(String interval) {
        this.interval = interval;
    }

    public boolean isNeedNestedTotalCount() {
        return needNestedTotalCount;
    }

    public void setNeedNestedTotalCount(boolean needNestedTotalCount) {
        this.needNestedTotalCount = needNestedTotalCount;
    }
}
