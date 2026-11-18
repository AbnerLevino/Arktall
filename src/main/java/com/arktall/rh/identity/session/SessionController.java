package com.arktall.rh.identity.session;

import com.arktall.rh.identity.authentication.AuthenticationService;
import com.arktall.rh.identity.person.Person;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final AuthenticationService authenticationService;
    private final SessionService sessionService;

    public SessionController(AuthenticationService authenticationService, SessionService sessionService) {
        this.authenticationService = authenticationService;
        this.sessionService = sessionService;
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

    public record OpenSessionRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RenewSessionRequest(@NotBlank String refreshToken) {
    }

    public record RevokeSessionRequest(@NotBlank String refreshToken) {
    }

    public record SessionResponse(String accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
    }

    public record RenewSessionResponse(String accessToken) {
    }
}
