package com.arktall.core.task;

import com.arktall.core.task.exception.TaskException;
import com.arktall.membership.MembershipRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Tarefa do núcleo (V26, DEC-RH-104): responsável, prazo, origem, estado e evidência. */
@Entity
@Table(name = "task")
public class Task {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TaskKind kind;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignee_role", length = 20)
    private MembershipRole assigneeRole;

    @Column(name = "assignee_membership_id")
    private UUID assigneeMembershipId;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "source_module", nullable = false, length = 30)
    private String sourceModule;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType;

    @Column(name = "source_id", nullable = false)
    private UUID sourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "evidence_file_id")
    private UUID evidenceFileId;

    @Column(name = "completed_by_membership_id")
    private UUID completedByMembershipId;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Task() {
    }

    Task(UUID id, UUID companyId, TaskKind kind, String title, MembershipRole assigneeRole, LocalDate dueDate,
         Source source, UUID createdBy, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.kind = kind;
        this.title = title;
        this.assigneeRole = assigneeRole;
        this.dueDate = dueDate;
        this.sourceModule = source.module();
        this.sourceType = source.type();
        this.sourceId = source.id();
        this.status = TaskStatus.OPEN;
        this.createdByMembershipId = createdBy;
        this.createdAt = now;
    }

    void complete(UUID evidenceFileId, UUID by, Instant now) {
        if (status != TaskStatus.OPEN) {
            throw new TaskException("Essa tarefa já foi encerrada.");
        }
        this.status = TaskStatus.DONE;
        this.evidenceFileId = evidenceFileId;
        this.completedByMembershipId = by;
        this.completedAt = now;
    }

    void cancel() {
        if (status == TaskStatus.OPEN) {
            this.status = TaskStatus.CANCELLED;
        }
    }

    /** Origem da tarefa: módulo e entidade que a criaram (o núcleo não conhece o módulo, só o endereço). */
    public record Source(String module, String type, UUID id) {
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public TaskKind getKind() {
        return kind;
    }

    public String getTitle() {
        return title;
    }

    public MembershipRole getAssigneeRole() {
        return assigneeRole;
    }

    public UUID getAssigneeMembershipId() {
        return assigneeMembershipId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getSourceModule() {
        return sourceModule;
    }

    public String getSourceType() {
        return sourceType;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public UUID getEvidenceFileId() {
        return evidenceFileId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
