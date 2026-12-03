package com.example.model;

/**
 * Represents a single solved calculation entry stored in history.
 */
public class HistoryItem {
    private final String id;
    private final String expression;
    private final String result;
    private final long timestamp;

    public HistoryItem(String id, String expression, String result, long timestamp) {
        this.id = id;
        this.expression = expression;
        this.result = result;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public String getExpression() {
        return expression;
    }

    public String getResult() {
        return result;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
