package com.arktall.core.audit;

import java.util.UUID;

/** Quem fez a ação: a pessoa e, quando houver, o vínculo com que agiu. Nulo nos dois = o sistema (rotina). */
public record Actor(UUID personId, UUID membershipId) {

    public static final Actor SYSTEM = new Actor(null, null);
}
