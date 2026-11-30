package com.arktall.identity.person;

import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Porta de leitura do módulo {@code identity} para outros módulos: devolve dados públicos de pessoas (hoje, só o
 * e-mail) sem expor a entidade {@link Person} nem o hash de senha.
 */
@Service
public class PersonDirectory {

    private final PersonRepository personRepository;

    public PersonDirectory(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    /** E-mail de cada pessoa pedida; ids que não existem ficam de fora do mapa. */
    public Map<UUID, String> emailsByIds(Collection<UUID> personIds) {
        if (personIds.isEmpty()) {
            return Map.of();
        }
        return personRepository.findAllById(personIds).stream()
                .collect(Collectors.toMap(Person::getId, Person::getEmail, (a, b) -> a));
    }

    public Optional<UUID> findIdByEmail(String email) {
        return personRepository.findByEmailIgnoreCase(email).map(Person::getId);
    }

    public String emailOf(UUID personId) {
        return emailsByIds(List.of(personId)).get(personId);
    }

    public Optional<Person> find(UUID personId) {
        return personRepository.findById(personId);
    }
}
