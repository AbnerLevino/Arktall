package com.arktall.identity.session;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

interface LoginHandoffRepository extends JpaRepository<LoginHandoff, UUID> {

    /** Com trava de linha: duas trocas simultâneas do mesmo código não abrem duas sessões. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LoginHandoff> findByCodeHash(String codeHash);
}
