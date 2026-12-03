package com.arktall.identity.authentication;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Clientes OAuth do Google e da Microsoft (DEC-RH-81), montados só para os provedores com credencial configurada.
 * Sem {@code GOOGLE_CLIENT_ID}/{@code MICROSOFT_CLIENT_ID}, o provedor não existe: o botão não aparece e
 * {@code /oauth2/authorization/<id>} falha. (Não usamos as propriedades {@code spring.security.oauth2.client} porque o
 * Spring Boot recusa registro com id vazio — e "não configurado" precisa ser um estado válido.)
 */
@Component
public class OAuthClients implements ClientRegistrationRepository {

    /** Retorno do provedor: o Spring Security trata este caminho. Registrar no Google Cloud e no Entra. */
    private static final String REDIRECT_URI = "{baseUrl}/login/oauth2/code/{registrationId}";
    private static final String MICROSOFT = "https://login.microsoftonline.com/common";

    private final Map<String, ClientRegistration> registrations = new LinkedHashMap<>();

    public OAuthClients(@Value("${arktall.oauth.google.client-id:}") String googleId,
                        @Value("${arktall.oauth.google.client-secret:}") String googleSecret,
                        @Value("${arktall.oauth.microsoft.client-id:}") String microsoftId,
                        @Value("${arktall.oauth.microsoft.client-secret:}") String microsoftSecret) {
        if (!googleId.isBlank()) {
            add(CommonOAuth2Provider.GOOGLE.getBuilder(ExternalProvider.GOOGLE.registrationId())
                    .clientId(googleId)
                    .clientSecret(googleSecret)
                    .redirectUri(REDIRECT_URI)
                    .build());
        }
        if (!microsoftId.isBlank()) {
            // Tenant "common": contas corporativas (Entra ID) e pessoais. Sem userinfo: tudo vem do ID token, onde
            // está o xms_edov (declaração opcional configurada no registro do app).
            add(ClientRegistration.withRegistrationId(ExternalProvider.MICROSOFT.registrationId())
                    .clientId(microsoftId)
                    .clientSecret(microsoftSecret)
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri(REDIRECT_URI)
                    .scope("openid", "profile", "email")
                    .authorizationUri(MICROSOFT + "/oauth2/v2.0/authorize")
                    .tokenUri(MICROSOFT + "/oauth2/v2.0/token")
                    .jwkSetUri(MICROSOFT + "/discovery/v2.0/keys")
                    .userNameAttributeName(IdTokenClaimNames.SUB)
                    .clientName("Microsoft")
                    .build());
        }
    }

    private void add(ClientRegistration registration) {
        registrations.put(registration.getRegistrationId(), registration);
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        return registrations.get(registrationId);
    }

    /** Ids dos provedores configurados, para as telas mostrarem só os botões que funcionam. */
    public List<String> configuredProviders() {
        return List.copyOf(registrations.keySet());
    }
}
