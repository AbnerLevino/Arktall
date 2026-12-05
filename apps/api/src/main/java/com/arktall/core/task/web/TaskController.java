package com.arktall.core.task.web;

import com.arktall.core.task.TaskService;
import com.arktall.core.task.web.dto.TaskResponse;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Tarefas abertas da empresa, para o Início do RH (fatia 8) e os módulos. Por enquanto, só RH e administrador. */
@RestController
@RequestMapping("/api/companies/{companyId}/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> open(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context) {
        return ResponseEntity.ok(taskService.open(context.companyId()).stream()
                .map(t -> new TaskResponse(t.getId(), t.getKind(), t.getTitle(), t.getAssigneeRole(), t.getDueDate(),
                        t.getSourceModule(), t.getSourceType(), t.getSourceId(), t.getStatus(), t.getCompletedAt(),
                        t.getCreatedAt()))
                .toList());
    }
}
