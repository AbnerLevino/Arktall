package com.arktall.identity.person;

import com.arktall.identity.person.exception.EmailAlreadyInUseException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class RegistrationService {

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(PersonRepository personRepository, PasswordEncoder passwordEncoder) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Person register(String email, String rawPassword) {
        return register(email, null, rawPassword);
    }

    public Person register(String email, String name, String rawPassword) {
        if (personRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyInUseException(email);
        }
        Person person = new Person(UUID.randomUUID(), email, blankToNull(name), passwordEncoder.encode(rawPassword),
                Instant.now());
        return personRepository.save(person);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
