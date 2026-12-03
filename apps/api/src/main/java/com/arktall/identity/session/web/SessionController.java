package com.arktall.identity.session.web;

import com.arktall.identity.authentication.OAuthClients;
import com.arktall.identity.session.LoginHandoffService;
import com.arktall.identity.session.web.dto.HandoffRequest;
import com.arktall.identity.session.web.dto.LoginProvidersResponse;
import org.springframework.web.bind.annotation.GetMapping;
import com.arktall.identity.authentication.AuthenticationService;
import com.arktall.identity.person.Person;
import com.arktall.identity.session.SessionService;
import com.arktall.identity.session.web.dto.OpenSessionRequest;
import com.arktall.identity.session.web.dto.RenewSessionRequest;
import com.arktall.identity.session.web.dto.RenewSessionResponse;
import com.arktall.identity.session.web.dto.RevokeSessionRequest;
import com.arktall.identity.session.web.dto.SessionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final AuthenticationService authenticationService;
    private final SessionService sessionService;
    private final LoginHandoffService handoffService;
    private final OAuthClients oauthClients;

    public SessionController(AuthenticationService authenticationService, SessionService sessionService,
                             LoginHandoffService handoffService, OAuthClients oauthClients) {
        this.authenticationService = authenticationService;
        this.sessionService = sessionService;
        this.handoffService = handoffService;
        this.oauthClients = oauthClients;
    }

    /** Volta do Google/Microsoft (DEC-RH-81): troca o código de uso único pela sessão do Arktall. */
    @PostMapping("/handoff")
    public ResponseEntity<SessionResponse> handoff(@Valid @RequestBody HandoffRequest request) {
        SessionService.IssuedSession issued = handoffService.redeem(request.code());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SessionResponse(issued.accessToken(), issued.refreshToken(), issued.refreshTokenExpiresAt()));
    }

    /** Quais botões de login externo mostrar. */
    @GetMapping("/providers")
    public ResponseEntity<LoginProvidersResponse> providers() {
        return ResponseEntity.ok(new LoginProvidersResponse(oauthClients.configuredProviders()));
    }

    @PostMapping
    public ResponseEntity<SessionResponse> open(@Valid @RequestBody OpenSessionRequest request) {
        Person person = authenticationService.authenticate(request.email(), request.password());
        SessionService.IssuedSession issued = sessionService.open(person.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SessionResponse(issued.accessToken(), issued.refreshToken(), issued.refreshTokenExpiresAt()));
    }

    @PostMapping("/renew")
    public ResponseEntity<RenewSessionResponse> renew(@Valid @RequestBody RenewSessionRequest request) {
        String accessToken = sessionService.renew(request.refreshToken());
        return ResponseEntity.ok(new RenewSessionResponse(accessToken));
    }

    @DeleteMapping
    public ResponseEntity<Void> revoke(@Valid @RequestBody RevokeSessionRequest request) {
        sessionService.revoke(request.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
