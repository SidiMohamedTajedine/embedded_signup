package com.example.myproject.service.dto;

public interface ProgressTracker {
    void init(String progressId, int total);
    void increment(String progressId, int increment);
    void complete(String progressId);
    ProgressStatus getProgress(String progressId);
}
