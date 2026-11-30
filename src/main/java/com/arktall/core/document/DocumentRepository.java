package com.arktall.core.document;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findByMembershipId(UUID membershipId);

    List<Document> findByAdmissionItemIdInOrderByCreatedAtAsc(Collection<UUID> admissionItemIds);

    boolean existsBySupersedesDocumentId(UUID documentId);

    Optional<Document> findFirstByFileId(UUID fileId);

    List<Document> findByDisposedAtIsNullAndLegalHoldFalseAndDisposalEligibleAtIsNullAndRetainUntilBefore(
            LocalDate date);

    List<Document> findByDisposedAtIsNullAndDisposalEligibleAtIsNotNullOrderByRetainUntilAsc();
}
