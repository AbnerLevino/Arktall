package com.arktall.rh.membership.membership;

import com.arktall.rh.identity.person.PersonDirectory;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MembershipQueryServiceTest {

    private final MembershipRepository membershipRepository = mock(MembershipRepository.class);
    private final PersonDirectory personDirectory = mock(PersonDirectory.class);
    private final MembershipQueryService service = new MembershipQueryService(membershipRepository, personDirectory);

    private final UUID companyId = UUID.randomUUID();

    @Test
    void listsOpenMembershipsByDefaultWithEmailsSortedByEmail() {
        Membership zeca = employee(UUID.randomUUID());
        Membership ana = employee(UUID.randomUUID());
        when(membershipRepository.findByCompanyIdAndEndDateIsNull(companyId)).thenReturn(List.of(zeca, ana));
        when(personDirectory.emailsByIds(anyList())).thenReturn(Map.of(
                zeca.getPersonId(), "zeca@example.com",
                ana.getPersonId(), "Ana@example.com"));

        List<MembershipQueryService.MemberSummary> members = service.listMembers(companyId, false);

        assertThat(members).extracting(MembershipQueryService.MemberSummary::email)
                .containsExactly("Ana@example.com", "zeca@example.com");
        verify(membershipRepository, never()).findByCompanyId(companyId);
    }

    @Test
    void includesEndedMembershipsWhenAsked() {
        Membership ended = employee(UUID.randomUUID());
        when(membershipRepository.findByCompanyId(companyId)).thenReturn(List.of(ended));
        when(personDirectory.emailsByIds(anyList())).thenReturn(Map.of(ended.getPersonId(), "x@example.com"));

        assertThat(service.listMembers(companyId, true)).hasSize(1);
        verify(membershipRepository, never()).findByCompanyIdAndEndDateIsNull(companyId);
    }

    private Membership employee(UUID personId) {
        return new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE, MembershipRole.MEMBER,
                null, null, LocalDate.now(), Instant.now());
    }
}
