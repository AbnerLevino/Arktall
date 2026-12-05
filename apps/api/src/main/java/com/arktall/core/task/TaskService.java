package com.arktall.core.task;

import com.arktall.membership.MembershipRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Tarefas do núcleo (DEC-RH-104). Os módulos abrem e fecham tarefas pela origem; o núcleo não sabe o que é uma
 * admissão. Roda dentro da transação do módulo (RLS já aplicado pela rota de empresa).
 */
@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    /** Abre a tarefa, ou devolve a que já está aberta para a mesma origem e tipo (idempotente). */
    @Transactional
    public Task open(UUID companyId, TaskKind kind, String title, MembershipRole assigneeRole, LocalDate dueDate,
                     Task.Source source, UUID createdBy) {
        return latest(companyId, source, kind).filter(t -> t.getStatus() == TaskStatus.OPEN)
                .orElseGet(() -> repository.save(new Task(UUID.randomUUID(), companyId, kind, title, assigneeRole,
                        dueDate, source, createdBy, Instant.now())));
    }

    @Transactional(readOnly = true)
    public Optional<Task> latest(UUID companyId, Task.Source source, TaskKind kind) {
        return repository.findFirstByCompanyIdAndSourceTypeAndSourceIdAndKindOrderByCreatedAtDesc(companyId,
                source.type(), source.id(), kind);
    }

    @Transactional
    public Task complete(Task task, UUID evidenceFileId, UUID by) {
        task.complete(evidenceFileId, by, Instant.now());
        return repository.save(task);
    }

    @Transactional
    public void cancelOpen(UUID companyId, Task.Source source, TaskKind kind) {
        latest(companyId, source, kind).ifPresent(t -> {
            t.cancel();
            repository.save(t);
        });
    }

    @Transactional(readOnly = true)
    public List<Task> open(UUID companyId) {
        return repository.findByCompanyIdAndStatusOrderByDueDateAscCreatedAtAsc(companyId, TaskStatus.OPEN);
    }
}
