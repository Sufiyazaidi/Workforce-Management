package com.railse.hiring.workforcemgmt.repository;

import com.railse.hiring.workforcemgmt.model.TaskComment;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
public class InMemoryTaskCommentRepository implements TaskCommentRepository {

    private final Map<Long, TaskComment> store = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @Override
    public TaskComment save(TaskComment comment) {
        if (comment.getId() == null) {
            comment.setId(idCounter.getAndIncrement());
        }
        store.put(comment.getId(), comment);
        return comment;
    }

    @Override
    public List<TaskComment> findByTaskId(Long taskId) {
        return store.values().stream()
                .filter(c -> c.getTaskId().equals(taskId))
                .collect(Collectors.toList());
    }

    @Override
    public List<TaskComment> findAll() {
        return new ArrayList<>(store.values());
    }
}
