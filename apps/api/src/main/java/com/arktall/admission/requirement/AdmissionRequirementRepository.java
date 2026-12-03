package com.arktall.admission.requirement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AdmissionRequirementRepository extends JpaRepository<AdmissionRequirement, UUID> {

    /**
     * Itens ativos que o tipo de contrato exige, visíveis à empresa do contexto (os da plataforma e os dela — o RLS
     * filtra). Só a versão mais nova de cada código; se a empresa tiver um item com o mesmo código, ele vale no
     * lugar do da plataforma.
     */
    @Query(value = """
            select distinct on (r.code) r.*
            from admission_requirement r
            join admission_requirement_contract_type t on t.requirement_id = r.id
            where r.active and t.employment_type = :employmentType
            order by r.code, (r.company_id is null), r.version desc
            """, nativeQuery = true)
    List<AdmissionRequirement> findForEmploymentType(@Param("employmentType") String employmentType);
}
