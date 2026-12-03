package com.arktall.identity.authentication;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** DEC-RH-81: só existe o provedor com credencial; "nenhum configurado" é um estado válido. */
class OAuthClientsTest {

    @Test
    void withoutCredentialsThereIsNoProvider() {
        var clients = new OAuthClients("", "", "", "");
        assertThat(clients.configuredProviders()).isEmpty();
        assertThat(clients.findByRegistrationId("google")).isNull();
    }

    @Test
    void eachProviderAppearsOnlyWithItsCredential() {
        var clients = new OAuthClients("g-id", "g-secret", "", "");
        assertThat(clients.configuredProviders()).containsExactly("google");
        assertThat(clients.findByRegistrationId("google").getScopes()).contains("openid", "email");

        var both = new OAuthClients("g-id", "g-secret", "m-id", "m-secret");
        assertThat(both.configuredProviders()).containsExactly("google", "microsoft");
        assertThat(both.findByRegistrationId("microsoft").getProviderDetails().getAuthorizationUri())
                .startsWith("https://login.microsoftonline.com/common/");
    }
}
