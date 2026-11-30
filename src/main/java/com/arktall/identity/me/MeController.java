package com.arktall.identity.me;

import com.arktall.company.company.CompanyStatus;
import com.arktall.membership.membership.MembershipRole;
import com.arktall.membership.membership.MembershipType;
import com.arktall.shared.authorization.AuthenticatedPerson;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** {@code GET /api/me}: alimenta o menu, a troca de empresa e a entrada do admitido (MVP-1 §5.3, passo 1b). */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final MeService meService;

    public MeController(MeService meService) {
        this.meService = meService;
    }

    @GetMapping
    public ResponseEntity<MeResponse> me(AuthenticatedPerson person) {
        MeService.Me me = meService.me(person.personId());
        return ResponseEntity.ok(new MeResponse(
                new PersonInfo(me.person().getId(), me.person().getName(), me.person().getEmail()),
                me.platformAdmin(),
                me.companies().stream()
                        .map(c -> new MyCompanyResponse(c.company().getId(), c.company().getLegalName(),
                                c.company().getTradeName(), c.company().getStatus(), c.membership().getId(),
                                c.membership().getType(), c.membership().getRole()))
                        .toList()));
    }

    public record MeResponse(PersonInfo person, boolean platformAdmin, List<MyCompanyResponse> companies) {
    }

    public record PersonInfo(UUID id, String name, String email) {
    }

    public record MyCompanyResponse(UUID companyId, String legalName, String tradeName, CompanyStatus status,
                                    UUID membershipId, MembershipType membershipType, MembershipRole role) {
    }
}
