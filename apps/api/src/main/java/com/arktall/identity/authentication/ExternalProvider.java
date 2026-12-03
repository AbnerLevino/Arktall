package com.arktall.identity.authentication;

import java.util.Map;

/**
 * Provedores de login externo (DEC-RH-81) e a regra de cada um para confiar no e-mail.
 * O id de registro ({@code google}, {@code microsoft}) é o que aparece nas URLs do OAuth.
 */
public enum ExternalProvider {

    /** Google: o ID token traz {@code email_verified}. */
    GOOGLE("google") {
        @Override
        public boolean emailVerified(Map<String, Object> claims) {
            return isTrue(claims.get("email_verified"));
        }
    },

    /**
     * Microsoft (Entra ID): o {@code email} não é garantidamente verificado — um administrador de outro tenant pode
     * pôr o e-mail de outra pessoa na conta (ataque "nOAuth"). Só vale com a declaração opcional {@code xms_edov}
     * ("e-mail domain owner verified"), que precisa ser ligada no registro do app no Entra.
     */
    MICROSOFT("microsoft") {
        @Override
        public boolean emailVerified(Map<String, Object> claims) {
            return isTrue(claims.get("xms_edov"));
        }
    };

    private final String registrationId;

    ExternalProvider(String registrationId) {
        this.registrationId = registrationId;
    }

    public String registrationId() {
        return registrationId;
    }

    /** O provedor afirma que o e-mail é da pessoa? Sem afirmação, não liga por e-mail. */
    public abstract boolean emailVerified(Map<String, Object> claims);

    public static ExternalProvider fromRegistrationId(String registrationId) {
        for (ExternalProvider p : values()) {
            if (p.registrationId.equals(registrationId)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Provedor desconhecido: " + registrationId);
    }

    private static boolean isTrue(Object value) {
        return Boolean.TRUE.equals(value) || "true".equals(value) || "1".equals(value)
                || (value instanceof Number n && n.intValue() == 1);
    }
}
