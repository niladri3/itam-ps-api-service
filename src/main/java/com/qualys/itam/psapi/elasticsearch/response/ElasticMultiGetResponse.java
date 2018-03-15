package com.qualys.itam.psapi.elasticsearch.response;

import java.util.Map;

public class ElasticMultiGetResponse {
    private String index;
    private String type;
    private String id;
    private long version;
    private Map<String, Object> data;

    public ElasticMultiGetResponse(String index, String type, String id, long version, Map<String, Object> data) {
        this.index = index;
        this.type = type;
        this.id = id;
        this.version = version;
        this.data = data;
    }

    public String getIndex() {
        return index;
    }

    public String getType() {
        return type;
    }

    public String getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public Map<String, Object> getData() {
        return data;
    }
}
