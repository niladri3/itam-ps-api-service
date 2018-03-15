package com.qualys.itam.psapi.elasticsearch.response;

import lombok.ToString;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@ToString
public class ElasticResult {
    private String scrollId;
    private LinkedHashMap<String, Long> count;
    private LinkedList<Map<String,Object>> data;
    private long totalCount;
    public static String COUNT = "count";

    public ElasticResult() {
        count = new LinkedHashMap<>();
        totalCount = 0l;
    }

    public Map<String, Long> getCount() {
        return count;
    }

    public void setCount(LinkedHashMap<String, Long> count) {
        this.count = count;
    }

    public List<Map<String, Object>> getData() {
        return data;
    }

    public void setData(LinkedList<Map<String, Object>> data) {
        this.data = data;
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
