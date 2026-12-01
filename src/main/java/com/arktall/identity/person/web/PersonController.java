package com.arktall.identity.person.web;

import com.arktall.identity.person.Person;
import com.arktall.identity.person.RegistrationService;
import com.arktall.identity.person.web.dto.PersonResponse;
import com.arktall.identity.person.web.dto.RegisterPersonRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
