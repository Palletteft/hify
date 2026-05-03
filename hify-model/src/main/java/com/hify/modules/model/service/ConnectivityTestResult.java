package com.hify.modules.model.service;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ConnectivityTestResult {

    private boolean success;
    private long latencyMs;
    private int modelCount;
    private int syncedCount;
    private List<String> syncedModelIds;
    private String errorMessage;

    public static ConnectivityTestResult ok(long latencyMs, int modelCount, int syncedCount, List<String> syncedModelIds) {
        return new ConnectivityTestResult(true, latencyMs, modelCount, syncedCount, syncedModelIds, null);
    }

    public static ConnectivityTestResult fail(String errorMessage) {
        return new ConnectivityTestResult(false, 0, 0, 0, null, errorMessage);
    }
}
