package com.arktall.identity.authentication;

import com.arktall.identity.authentication.exception.InvalidCredentialsException;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthenticationServiceTest {

    private final PersonRepository personRepository = mock(PersonRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AuthenticationService authenticationService =
            new AuthenticationService(personRepository, passwordEncoder);

    @Test
    void authenticatesWithCorrectPassword() {
        Person person = new Person(UUID.randomUUID(), "ana@example.com",
                passwordEncoder.encode("senha-forte-123"), Instant.now());
        when(personRepository.findByEmailIgnoreCase("ana@example.com")).thenReturn(Optional.of(person));

        Person authenticated = authenticationService.authenticate("ana@example.com", "senha-forte-123");

        assertThat(authenticated.getId()).isEqualTo(person.getId());
    }

    @Test
    void rejectsWrongPassword() {
        Person person = new Person(UUID.randomUUID(), "ana@example.com",
                passwordEncoder.encode("senha-forte-123"), Instant.now());
        when(personRepository.findByEmailIgnoreCase("ana@example.com")).thenReturn(Optional.of(person));

        assertThatThrownBy(() -> authenticationService.authenticate("ana@example.com", "senha-errada"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void rejectsUnknownEmail() {
        when(personRepository.findByEmailIgnoreCase("desconhecido@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.authenticate("desconhecido@example.com", "qualquer"))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
