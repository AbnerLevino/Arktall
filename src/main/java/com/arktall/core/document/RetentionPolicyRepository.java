package com.arktall.core.document;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface RetentionPolicyRepository extends JpaRepository<RetentionPolicy, UUID> {

    /** Política vigente para o tipo na data (a mais recente com valid_from ≤ data). */
    Optional<RetentionPolicy> findFirstByDocumentTypeCodeAndValidFromLessThanEqualOrderByValidFromDesc(
            String documentTypeCode, LocalDate date);
}
