package com.arktall.identity.authentication;

import com.arktall.identity.authentication.exception.ExternalEmailNotVerifiedException;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Decide em qual pessoa entra quem fez login no Google/Microsoft (DEC-RH-81):
 * <ol>
 *   <li>conta já ligada (mesmo provedor e {@code sub}) → a pessoa ligada, mesmo que o e-mail tenha mudado;</li>
 *   <li>senão, só com e-mail verificado pelo provedor: pessoa com esse e-mail → liga; nenhuma → cria e liga.</li>
 * </ol>
 */
@Service
public class ExternalLoginService {

    private final ExternalIdentityRepository identityRepository;
    private final PersonRepository personRepository;

    public ExternalLoginService(ExternalIdentityRepository identityRepository, PersonRepository personRepository) {
        this.identityRepository = identityRepository;
        this.personRepository = personRepository;
    }

    @Transactional
    public UUID resolvePerson(ExternalProvider provider, String subject, Map<String, Object> claims) {
        var linked = identityRepository.findByProviderAndSubject(provider, subject);
        if (linked.isPresent()) {
            return linked.get().getPersonId();
        }
        String email = claims.get("email") instanceof String s && !s.isBlank() ? s.strip() : null;
        if (email == null || !provider.emailVerified(claims)) {
            throw new ExternalEmailNotVerifiedException();
        }
        Instant now = Instant.now();
        Person person = personRepository.findByEmailIgnoreCase(email).orElseGet(() -> personRepository.save(
                new Person(UUID.randomUUID(), email, displayName(claims), null, now)));
        identityRepository.save(new ExternalIdentity(UUID.randomUUID(), person.getId(), provider, subject, now));
        return person.getId();
    }

    private static String displayName(Map<String, Object> claims) {
        Object name = claims.get("name");
        if (!(name instanceof String s) || s.isBlank()) {
            return null;
        }
        String trimmed = s.strip();
        return trimmed.length() > 150 ? trimmed.substring(0, 150) : trimmed;
    }
}
