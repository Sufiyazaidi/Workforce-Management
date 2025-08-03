package com.railse.hiring.workforcemgmt.service.impl;


import com.railse.hiring.workforcemgmt.common.exception.ResourceNotFoundException;
import com.railse.hiring.workforcemgmt.dto.*;
import com.railse.hiring.workforcemgmt.mapper.ITaskManagementMapper;
import com.railse.hiring.workforcemgmt.model.TaskManagement;
import com.railse.hiring.workforcemgmt.model.TaskComment;
import com.railse.hiring.workforcemgmt.model.TaskActivity;
import com.railse.hiring.workforcemgmt.common.model.enums.Task;
import com.railse.hiring.workforcemgmt.common.model.enums.TaskStatus;
import com.railse.hiring.workforcemgmt.common.model.enums.Priority;
import com.railse.hiring.workforcemgmt.repository.TaskActivityRepository;
import com.railse.hiring.workforcemgmt.repository.TaskCommentRepository;
import com.railse.hiring.workforcemgmt.repository.TaskRepository;
import com.railse.hiring.workforcemgmt.service.TaskManagementService;
import org.springframework.stereotype.Service;


import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Comparator;


@Service
public class TaskManagementServiceImpl implements TaskManagementService {


   private final TaskRepository taskRepository;
   private final ITaskManagementMapper taskMapper;
       private final TaskActivityRepository activityRepository;
    private final TaskCommentRepository commentRepository;




   public TaskManagementServiceImpl(TaskRepository taskRepository, ITaskManagementMapper taskMapper, TaskActivityRepository activityRepository,TaskCommentRepository commentRepository) {
       this.taskRepository = taskRepository;
       this.taskMapper = taskMapper;
       this.activityRepository=activityRepository;
       this.commentRepository=commentRepository;
   }


   @Override
   public TaskManagementDto findTaskById(Long id) {
       TaskManagement task = taskRepository.findById(id)
               .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
       return taskMapper.modelToDto(task);
   }


   @Override
   public List<TaskManagementDto> createTasks(TaskCreateRequest createRequest) {
       List<TaskManagement> createdTasks = new ArrayList<>();
       for (TaskCreateRequest.RequestItem item : createRequest.getRequests()) {
           TaskManagement newTask = new TaskManagement();
           newTask.setReferenceId(item.getReferenceId());
           newTask.setReferenceType(item.getReferenceType());
           newTask.setTask(item.getTask());
           newTask.setAssigneeId(item.getAssigneeId());
           newTask.setPriority(item.getPriority());
           newTask.setTaskDeadlineTime(item.getTaskDeadlineTime());
           newTask.setStatus(TaskStatus.ASSIGNED);
           newTask.setCreatedAt(System.currentTimeMillis());
           newTask.setDescription("New task created.");
           TaskManagement savedTask = taskRepository.save(newTask);
           createdTasks.add(savedTask);
           
           // Log activity
           logActivity(savedTask.getId(), item.getAssigneeId(), "Task created", "CREATED");
       }
       return taskMapper.modelListToDtoList(createdTasks);
   }


   @Override
   public List<TaskManagementDto> updateTasks(UpdateTaskRequest updateRequest) {
       List<TaskManagement> updatedTasks = new ArrayList<>();
       for (UpdateTaskRequest.RequestItem item : updateRequest.getRequests()) {
           TaskManagement task = taskRepository.findById(item.getTaskId())
                   .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + item.getTaskId()));


           if (item.getTaskStatus() != null) {
               task.setStatus(item.getTaskStatus());
           }
           if (item.getDescription() != null) {
               task.setDescription(item.getDescription());
           }
           updatedTasks.add(taskRepository.save(task));
       }
       return taskMapper.modelListToDtoList(updatedTasks);
   }


   @Override
   public String assignByReference(AssignByReferenceRequest request) {

       List<TaskManagement> existingTasks = taskRepository.findByReferenceIdAndReferenceType(request.getReferenceId(), request.getReferenceType());


       
           List<TaskManagement> tasksOfType = existingTasks.stream()
                   .filter(t -> t.getStatus() != TaskStatus.COMPLETED)
                   .collect(Collectors.toList());


           // BUG #1 is here. It should assign one and cancel the rest.
           // Instead, it reassigns ALL of them.
           if (!tasksOfType.isEmpty()) {
               for (TaskManagement taskToUpdate : tasksOfType) {
                   taskToUpdate.setStatus(TaskStatus.CANCELLED);
                   taskRepository.save(taskToUpdate);
                   TaskManagement newTask = new TaskManagement();
                   newTask.setReferenceId(request.getReferenceId());
                   newTask.setReferenceType(request.getReferenceType());
                   newTask.setTask(taskToUpdate.getTask());
                   newTask.setAssigneeId(request.getAssigneeId());
                   newTask.setStatus(TaskStatus.ASSIGNED);
                   taskRepository.save(newTask);
               }
           } else {
               // Create a new task if none exist
               TaskManagement newTask = new TaskManagement();
               newTask.setReferenceId(request.getReferenceId());
               newTask.setReferenceType(request.getReferenceType());
               newTask.setTask(Task.getTasksByReferenceType(request.getReferenceType()).get(0));
               newTask.setAssigneeId(request.getAssigneeId());
               newTask.setStatus(TaskStatus.ASSIGNED);
               taskRepository.save(newTask);
           }
       
       return "Tasks assigned successfully for reference " + request.getReferenceId();
   }




  @Override
public List<TaskManagementDto> fetchTasksByDate(TaskFetchByDateRequest request) {
    List<TaskManagement> tasks = taskRepository.findByAssigneeIdIn(request.getAssigneeIds());

    List<TaskManagement> filteredTasks = tasks.stream()
        .filter(task -> {
            boolean isActive = task.getStatus() == TaskStatus.ASSIGNED || task.getStatus() == TaskStatus.STARTED;

            if (!isActive) return false;

            // If no date range is provided, return all active tasks
            if (request.getStartDate() == null || request.getEndDate() == null) {
                return true;
            }

            Long createdAt = task.getCreatedAt(); // Ensure this is not null
            if (createdAt == null) return false;

            boolean createdInRange = createdAt >= request.getStartDate() && createdAt <= request.getEndDate();
            boolean createdBeforeRange = createdAt < request.getStartDate();

            return createdInRange || createdBeforeRange;
        })
        .collect(Collectors.toList());

    return taskMapper.modelListToDtoList(filteredTasks);
}

    @Override
    public TaskManagementDto updateTaskPriority(UpdateTaskPriorityRequest request) {
        TaskManagement task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + request.getTaskId()));
        
        task.setPriority(request.getPriority());
        TaskManagement updatedTask = taskRepository.save(task);
        
        // Log activity
        logActivity(request.getTaskId(), request.getTaskId(), "Priority changed to " + request.getPriority(), "PRIORITY_CHANGED");
        
        return taskMapper.modelToDto(updatedTask);
    }

    @Override
    public List<TaskManagementDto> findTasksByPriority(Priority priority) {
        List<TaskManagement> tasks = taskRepository.findAll();
        List<TaskManagement> filteredTasks = tasks.stream()
                .filter(task -> task.getPriority() == priority)
                .collect(Collectors.toList());
        return taskMapper.modelListToDtoList(filteredTasks);
    }

    @Override
    public TaskDetailDto getTaskDetail(Long id) {
        TaskManagement task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
        
        TaskDetailDto detailDto = new TaskDetailDto();
        detailDto.setTask(taskMapper.modelToDto(task));
        
        // Get activities and comments (simplified - in real implementation would use separate repositories)
        List<TaskActivityDto> activities = getTaskActivities(id);
        List<TaskCommentDto> comments = getTaskComments(id);
        
        // Sort by timestamp
        activities.sort(Comparator.comparing(TaskActivityDto::getTimestamp));
        comments.sort(Comparator.comparing(TaskCommentDto::getTimestamp));
        
        detailDto.setActivities(activities);
        detailDto.setComments(comments);
        
        return detailDto;
    }

    @Override
public TaskCommentDto addComment(AddCommentRequest request) {
    TaskManagement task = taskRepository.findById(request.getTaskId())
            .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + request.getTaskId()));

    TaskComment comment = new TaskComment();
    comment.setTaskId(request.getTaskId());
    comment.setComment(request.getComment());
    comment.setUserId(request.getUserId());
    comment.setTimestamp(System.currentTimeMillis());
    TaskComment savedComment = commentRepository.save(comment);

    // Log activity
    logActivity(request.getTaskId(), request.getUserId(), "Added comment: " + request.getComment(), "COMMENT_ADDED");

    TaskCommentDto commentDto = new TaskCommentDto();
    commentDto.setId(savedComment.getId());
    commentDto.setTaskId(savedComment.getTaskId());
    commentDto.setComment(savedComment.getComment());
    commentDto.setUserId(savedComment.getUserId());
    commentDto.setTimestamp(savedComment.getTimestamp());

    return commentDto;
}

private void logActivity(Long taskId, Long userId, String activity, String activityType) {
    TaskActivity taskActivity = new TaskActivity();
    taskActivity.setTaskId(taskId);
    taskActivity.setUserId(userId);
    taskActivity.setActivity(activity);
    taskActivity.setActivityType(activityType);
    taskActivity.setTimestamp(System.currentTimeMillis());
    activityRepository.save(taskActivity);
}

    private List<TaskActivityDto> getTaskActivities(Long taskId) {
    return activityRepository.findAll().stream()
        .filter(a -> a.getTaskId().equals(taskId))
        .map(a -> {
            TaskActivityDto dto = new TaskActivityDto();
            dto.setTaskId(a.getTaskId());
            dto.setUserId(a.getUserId());
            dto.setActivity(a.getActivity());
            dto.setActivityType(a.getActivityType());
            dto.setTimestamp(a.getTimestamp());
            return dto;
        })
        .collect(Collectors.toList());
}

    private List<TaskCommentDto> getTaskComments(Long taskId) {
    return commentRepository.findAll().stream()
        .filter(c -> c.getTaskId().equals(taskId))
        .map(c -> {
            TaskCommentDto dto = new TaskCommentDto();
            dto.setId(c.getId());
            dto.setTaskId(c.getTaskId());
            dto.setComment(c.getComment());
            dto.setUserId(c.getUserId());
            dto.setTimestamp(c.getTimestamp());
            return dto;
        })
        .collect(Collectors.toList());
}
}


