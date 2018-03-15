package com.qualys.itam.psapi.elasticsearch.response;

import java.util.ArrayList;
import java.util.List;

public class ElasticBulkResult {
    private List<String> errorMessages;
    private int totalMessageCount;

    public ElasticBulkResult() {
        totalMessageCount = 0;
        errorMessages = new ArrayList<>();
    }

    public boolean isFailed() {
        return errorMessages.size() > 0;
    }

    public List<String> getErrorMessages() {
        return errorMessages;
    }

    public void setErrorMessages(List<String> errorMessages) {
        this.errorMessages = errorMessages;
    }

    public long getSuccessCount() {
        return totalMessageCount - errorMessages.size();
    }

    public long getFailedCount() {
        return errorMessages.size();
    }

    public long getTotalMessageCount() {
        return totalMessageCount;
    }

    public void setTotalMessageCount(int totalMessageCount) {
        this.totalMessageCount = totalMessageCount;
    }

    public void addErrorMessage(String errorMessage) {
        errorMessages.add(errorMessage);
    }
}
