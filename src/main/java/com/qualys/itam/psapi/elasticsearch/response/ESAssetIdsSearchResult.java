package com.qualys.itam.psapi.elasticsearch.response;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;


public class ESAssetIdsSearchResult {
    private String scrollId;
    private LinkedHashMap<String, Long> count;
    private LinkedList<String> ids;
    private String customerId;
    private long totalCount;
    public static final String COUNT = "count";

    public ESAssetIdsSearchResult() {
        count = new LinkedHashMap<>();
        ids = new LinkedList<>();
        totalCount = 0l;
    }

    public Map<String, Long> getCount() {
        return count;
    }

    public void setCount(LinkedHashMap<String, Long> count) {
        this.count = count;
    }

    public LinkedList<String> getIds() {
        return ids;
    }

    public void setIds(LinkedList<String> ids) {
        this.ids = ids;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public String getScrollId() {
        return scrollId;
    }

    public void setScrollId(String scrollId) {
        this.scrollId = scrollId;
    }
}


