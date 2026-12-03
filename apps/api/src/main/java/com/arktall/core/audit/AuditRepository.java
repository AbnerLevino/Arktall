package com.arktall.core.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AuditRepository extends JpaRepository<AuditEntry, UUID> {

    List<AuditEntry> findByCompanyIdAndEntityTypeAndEntityIdOrderByOccurredAtAsc(UUID companyId, String entityType,
                                                                                 UUID entityId);

    List<AuditEntry> findByCompanyIdAndEntityIdInOrderByOccurredAtAsc(UUID companyId, Collection<UUID> entityIds);
}
