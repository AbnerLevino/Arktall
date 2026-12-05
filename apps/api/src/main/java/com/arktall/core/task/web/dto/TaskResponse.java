package com.arktall.core.task.web.dto;

import com.arktall.core.task.TaskKind;
import com.arktall.core.task.TaskStatus;
import com.arktall.membership.MembershipRole;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TaskResponse(UUID id, TaskKind kind, String title, MembershipRole assigneeRole, LocalDate dueDate,
                           String sourceModule, String sourceType, UUID sourceId, TaskStatus status,
                           Instant completedAt, Instant createdAt) {
}
