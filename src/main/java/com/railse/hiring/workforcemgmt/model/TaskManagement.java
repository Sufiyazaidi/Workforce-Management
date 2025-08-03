package com.railse.hiring.workforcemgmt.model;


import com.railse.hiring.workforcemgmt.common.model.enums.ReferenceType;
import com.railse.hiring.workforcemgmt.common.model.enums.Priority;
import com.railse.hiring.workforcemgmt.common.model.enums.Task;
import com.railse.hiring.workforcemgmt.common.model.enums.TaskStatus;
import lombok.Data;


@Data
public class TaskManagement {
   private Long id;
   private Long referenceId;
   private ReferenceType referenceType;
   private Task task;
   private String description;
   private TaskStatus status;
   private Long assigneeId; // Simplified from Entity for this assignment
   private Long taskDeadlineTime;
   private Long createdAt;
   private Priority priority;
}
