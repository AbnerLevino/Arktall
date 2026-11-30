package com.arktall.core.document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentTemplateRepository extends JpaRepository<DocumentTemplate, UUID> {

    /**
     * Versões ativas de um código visíveis pela empresa do contexto (as dela e as da plataforma — o RLS já filtra),
     * as da empresa primeiro e, dentro de cada uma, a versão mais nova primeiro.
     */
    @Query("""
            select t from DocumentTemplate t
            where t.code = :code and t.active = true
            order by case when t.companyId is null then 1 else 0 end, t.version desc
            """)
    List<DocumentTemplate> findActiveByCode(@Param("code") String code);
}
