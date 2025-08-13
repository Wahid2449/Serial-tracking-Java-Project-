package com.university.accountstracker.model;

import java.time.LocalDateTime;

public class TimePrediction {
    private LocalDateTime estimatedTime;
    private boolean isToday;
    private String message;
    private int estimatedMinutes;
    private boolean crossesLunchBreak;
    private String confidence;
    private String reasoning;

    public TimePrediction() {
    }

    public TimePrediction(LocalDateTime estimatedTime, boolean isToday, String message, 
                         int estimatedMinutes, boolean crossesLunchBreak, String confidence, String reasoning) {
        this.estimatedTime = estimatedTime;
        this.isToday = isToday;
        this.message = message;
        this.estimatedMinutes = estimatedMinutes;
        this.crossesLunchBreak = crossesLunchBreak;
        this.confidence = confidence;
        this.reasoning = reasoning;
    }

    // Getters and Setters
    public LocalDateTime getEstimatedTime() {
        return estimatedTime;
    }

    public void setEstimatedTime(LocalDateTime estimatedTime) {
        this.estimatedTime = estimatedTime;
    }

    public boolean isToday() {
        return isToday;
    }

    public void setToday(boolean today) {
        isToday = today;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(int estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public boolean isCrossesLunchBreak() {
        return crossesLunchBreak;
    }

    public void setCrossesLunchBreak(boolean crossesLunchBreak) {
        this.crossesLunchBreak = crossesLunchBreak;
    }

    public String getConfidence() {
        return confidence;
    }

    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }
}
