package com.arktall.membership.invite.web;

import com.arktall.membership.invite.InviteService;
import com.arktall.membership.invite.web.dto.TokenRequest;
import com.arktall.shared.authorization.AuthenticatedPerson;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Convite por link, do lado de quem foi convidado. O token vai no corpo de um POST (nunca na URL da API), para não
 * aparecer em log de acesso.
 */
@RestController
@RequestMapping("/api/invites")
public class InviteController {

    private final InviteService inviteService;

    public InviteController(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    /** Pré-visualização pública (sem login): a tela de boas-vindas mostra a empresa antes de pedir conta. */
    @PostMapping("/preview")
    public ResponseEntity<InviteService.InvitePreview> preview(@Valid @RequestBody TokenRequest request) {
        return ResponseEntity.ok(inviteService.preview(request.token()));
    }

    @PostMapping("/accept")
    public ResponseEntity<InviteService.AcceptedInvite> accept(AuthenticatedPerson person,
                                                               @Valid @RequestBody TokenRequest request) {
        return ResponseEntity.ok(inviteService.accept(request.token(), person.personId()));
    }
}
