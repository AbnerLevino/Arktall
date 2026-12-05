package com.arktall.core.task;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findFirstByCompanyIdAndSourceTypeAndSourceIdAndKindOrderByCreatedAtDesc(UUID companyId,
                                                                                         String sourceType,
                                                                                         UUID sourceId,
                                                                                         TaskKind kind);

    List<Task> findByCompanyIdAndStatusOrderByDueDateAscCreatedAtAsc(UUID companyId, TaskStatus status);
}
