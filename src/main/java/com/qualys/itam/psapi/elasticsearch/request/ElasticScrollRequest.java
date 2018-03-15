package com.qualys.itam.psapi.elasticsearch.request;

public class ElasticScrollRequest {
    private String filter;
    private String sortParam;
    private int size;
    private long keepAlive; // in seconds

    /**
     * @return
     */
    public String getFilter() {
        return filter;
    }

    /**
     * @param filter
     */
    public void setFilter(String filter) {
        this.filter = filter;
    }

    /**
     * @return
     */
    public String getSortParam() {
        return sortParam;
    }

    /**
     * @param sortParam
     */
    public void setSortParam(String sortParam) {
        this.sortParam = sortParam;
    }

    /**
     * @return
     */
    public int getSize() {
        return size;
    }

    /**
     * @param size
     */
    public void setSize(int size) {
        this.size = size;
    }

    /**
     * @return
     */
    public long getKeepAlive() {
        return keepAlive;
    }

    /**
     * @param keepAlive
     */
    public void setKeepAlive(long keepAlive) {
        this.keepAlive = keepAlive;
    }
}
