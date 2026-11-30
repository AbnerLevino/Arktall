package com.arktall.company.company;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

    /** CNPJ em uso = existe empresa não encerrada com ele (empresa CLOSED libera o CNPJ para um cadastro novo). */
    boolean existsByTaxIdAndStatusNot(String taxId, CompanyStatus status);

    /**
     * Busca do Painel Arktall (DEC-RH-43): casa o texto em qualquer parte da razão social ou do nome fantasia,
     * sem diferenciar maiúsculas, ou o começo do CNPJ comparado sem pontuação (então "11.222" e "11222" acham a
     * mesma empresa). {@code namePattern} já vem com os curingas e escapado; {@code taxIdPrefix} vazio desliga a
     * busca por CNPJ.
     */
    @Query(value = """
            select * from company c
            where lower(c.legal_name) like :namePattern escape '\\'
               or lower(coalesce(c.trade_name, '')) like :namePattern escape '\\'
               or (:taxIdPrefix <> '' and upper(regexp_replace(c.tax_id, '[^0-9A-Za-z]', '', 'g'))
                       like :taxIdPrefix || '%')
            order by c.legal_name
            limit :maxResults
            """, nativeQuery = true)
    List<Company> search(@Param("namePattern") String namePattern, @Param("taxIdPrefix") String taxIdPrefix,
                         @Param("maxResults") int maxResults);

    /**
     * Busca a empresa travando a linha ({@code SELECT ... FOR UPDATE}) até o fim da transação, para serializar
     * operações administrativas concorrentes sobre a mesma empresa (DEC-RH-15).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Company c where c.id = :id")
    Optional<Company> findByIdForUpdate(@Param("id") UUID id);

    /** Ids de todas as empresas, para rotinas que rodam empresa por empresa (CompanyScopedRunner, DEC-RH-68). */
    @Query("select c.id from Company c order by c.createdAt")
    List<UUID> findAllIds();
}
