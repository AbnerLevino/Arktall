package com.arktall.admission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MedicalExamRepository extends JpaRepository<MedicalExam, UUID> {

    Optional<MedicalExam> findByAdmissionId(UUID admissionId);
}
