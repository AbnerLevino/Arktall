package com.arktall.rh.identity.authentication;

import com.arktall.rh.identity.person.Person;
import com.arktall.rh.identity.person.PersonRepository;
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
        if (!passwordEncoder.matches(rawPassword, person.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return person;
    }
}
