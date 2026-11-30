package com.arktall.membership.membership;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    Optional<Membership> findByPersonIdAndCompanyIdAndEndDateIsNull(UUID personId, UUID companyId);

    List<Membership> findByCompanyId(UUID companyId);

    List<Membership> findByCompanyIdAndEndDateIsNull(UUID companyId);

    /**
     * Vínculos da pessoa em todas as empresas (DEC-RH-54): passa pela função do banco {@code my_memberships}, a
     * única que liga a policy de "vínculos da própria pessoa". Precisa rodar dentro de uma transação.
     */
    @Query(value = "select * from my_memberships(:personId)", nativeQuery = true)
    List<Membership> findAllOfPerson(@Param("personId") UUID personId);
}
