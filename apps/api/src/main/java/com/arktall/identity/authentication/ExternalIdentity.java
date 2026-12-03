package com.arktall.identity.authentication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Conta do Google/Microsoft ligada a uma pessoa, pelo {@code sub} do provedor (DEC-RH-81). */
@Entity
@Table(name = "person_external_identity")
public class ExternalIdentity {

    @Id
    private UUID id;

    @Column(name = "person_id", nullable = false)
    private UUID personId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false)
    private ExternalProvider provider;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ExternalIdentity() {
    }

    ExternalIdentity(UUID id, UUID personId, ExternalProvider provider, String subject, Instant createdAt) {
        this.id = id;
        this.personId = personId;
        this.provider = provider;
        this.subject = subject;
        this.createdAt = createdAt;
    }

    public UUID getPersonId() {
        return personId;
    }
}
