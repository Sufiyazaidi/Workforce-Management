package com.railse.hiring.workforcemgmt.service;


import com.railse.hiring.workforcemgmt.dto.*;
import com.railse.hiring.workforcemgmt.common.model.enums.Priority;


import java.util.List;


public interface TaskManagementService {
   List<TaskManagementDto> createTasks(TaskCreateRequest request);
   List<TaskManagementDto> updateTasks(UpdateTaskRequest request);
   String assignByReference(AssignByReferenceRequest request);
   List<TaskManagementDto> fetchTasksByDate(TaskFetchByDateRequest request);
   TaskManagementDto findTaskById(Long id);
   TaskManagementDto updateTaskPriority(UpdateTaskPriorityRequest request);
   List<TaskManagementDto> findTasksByPriority(Priority priority);
   TaskDetailDto getTaskDetail(Long id);
   TaskCommentDto addComment(AddCommentRequest request);
}