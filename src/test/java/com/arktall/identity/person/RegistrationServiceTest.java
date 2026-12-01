package com.arktall.identity.person;

import com.arktall.identity.person.exception.EmailAlreadyInUseException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {

    private final PersonRepository personRepository = mock(PersonRepository.class);
    private final RegistrationService registrationService =
            new RegistrationService(personRepository, new BCryptPasswordEncoder());

    @Test
    void registersPersonWithHashedPassword() {
        when(personRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(personRepository.save(any(Person.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Person person = registrationService.register("ana@example.com", "senha-forte-123");

        assertThat(person.getEmail()).isEqualTo("ana@example.com");
        assertThat(person.getPasswordHash()).isNotEqualTo("senha-forte-123");
        verify(personRepository).save(any(Person.class));
    }

    @Test
    void rejectsDuplicateEmail() {
        when(personRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.register("ana@example.com", "senha-forte-123"))
                .isInstanceOf(EmailAlreadyInUseException.class);

        verify(personRepository, never()).save(any());
    }
}
