package com.arktall.membership.invite;

import com.arktall.shared.authorization.AuthenticatedPerson;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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

    public record TokenRequest(@NotBlank @Size(max = 100) String token) {
    }
}
