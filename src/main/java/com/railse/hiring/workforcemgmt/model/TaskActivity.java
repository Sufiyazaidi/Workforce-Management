package com.railse.hiring.workforcemgmt.model;

import lombok.Data;

@Data
public class TaskActivity {
    private Long id;
    private Long taskId;
    private String activity;
    private Long userId;
    private Long timestamp;
    private String activityType; // CREATED, UPDATED, COMMENT_ADDED, PRIORITY_CHANGED, etc.
} 