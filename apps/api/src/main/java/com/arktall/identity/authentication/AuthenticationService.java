package com.arktall.identity.authentication;

import com.arktall.identity.authentication.exception.InvalidCredentialsException;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthenticationService(PersonRepository personRepository, PasswordEncoder passwordEncoder) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Person authenticate(String email, String rawPassword) {
        Person person = personRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InvalidCredentialsException::new);
        // Quem só entra pelo Google/Microsoft não tem senha (DEC-RH-81): falha igual a senha errada.
        if (person.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, person.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return person;
    }
}
