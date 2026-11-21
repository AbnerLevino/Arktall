package com.arktall.rh.company.company;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

    /** CNPJ em uso = existe empresa não encerrada com ele (empresa CLOSED libera o CNPJ para um cadastro novo). */
    boolean existsByTaxIdAndStatusNot(String taxId, CompanyStatus status);

    /**
     * Busca a empresa travando a linha ({@code SELECT ... FOR UPDATE}) até o fim da transação, para serializar
     * operações administrativas concorrentes sobre a mesma empresa (DEC-RH-15).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Company c where c.id = :id")
    Optional<Company> findByIdForUpdate(@Param("id") UUID id);
}
