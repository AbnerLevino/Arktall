package com.arktall.identity.person;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/persons")
public class PersonController {

    private final RegistrationService registrationService;

    public PersonController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    public ResponseEntity<PersonResponse> register(@Valid @RequestBody RegisterPersonRequest request) {
        Person person = registrationService.register(request.email(), request.name(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(new PersonResponse(person.getId(), person.getEmail()));
    }

    public record RegisterPersonRequest(
            @NotBlank @Email String email,
            @Size(max = 150) String name,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record PersonResponse(UUID id, String email) {
    }
}
