package com.qualys.itam.psapi.elasticsearch.response;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ElasticInnerHitsResult {
    private Map<String, Object> source;
    private long totalHits;
    private long id;
    private List<ElasticInnerHitsResult> innerHits;

    @Override
    public String toString() {
        return "ElasticInnerHitsResult{" +
                "source=" + source +
                ", id=" + id +
                ", innerHits=" + innerHits +
                '}';
    }
}
