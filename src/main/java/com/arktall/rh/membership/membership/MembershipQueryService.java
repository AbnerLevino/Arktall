package com.arktall.rh.membership.membership;

import com.arktall.rh.identity.person.PersonDirectory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Leituras de vínculos para as telas (separadas do {@link MembershipService}, que só muda estado): a lista de
 * pessoas da empresa (tela Pessoas, MVP-1), já com o e-mail de cada uma.
 */
@Service
public class MembershipQueryService {

    private final MembershipRepository membershipRepository;
    private final PersonDirectory personDirectory;

    public MembershipQueryService(MembershipRepository membershipRepository, PersonDirectory personDirectory) {
        this.membershipRepository = membershipRepository;
        this.personDirectory = personDirectory;
    }

    /**
     * Pessoas da empresa: por padrão só vínculos em aberto (funcionários e candidatos); com
     * {@code includeEnded}, também os desligados. Ordenado por e-mail para a lista ficar estável.
     */
    public List<MemberSummary> listMembers(UUID companyId, boolean includeEnded) {
        List<Membership> memberships = includeEnded
                ? membershipRepository.findByCompanyId(companyId)
                : membershipRepository.findByCompanyIdAndEndDateIsNull(companyId);
        Map<UUID, String> emails = personDirectory.emailsByIds(
                memberships.stream().map(Membership::getPersonId).distinct().toList());
        return memberships.stream()
                .map(membership -> new MemberSummary(membership, emails.get(membership.getPersonId())))
                .sorted(Comparator.comparing(MemberSummary::email, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    public record MemberSummary(Membership membership, String email) {
    }
}
