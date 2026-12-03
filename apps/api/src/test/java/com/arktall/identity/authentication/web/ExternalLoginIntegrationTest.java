package com.arktall.identity.authentication.web;

import com.arktall.identity.authentication.ExternalLoginService;
import com.arktall.identity.authentication.ExternalProvider;
import com.arktall.identity.authentication.exception.ExternalEmailNotVerifiedException;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.person.RegistrationService;
import com.arktall.identity.session.LoginHandoffService;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** DEC-RH-81: login com Google e Microsoft — ligação por e-mail verificado, pelo sub depois, e código de uso único. */
class ExternalLoginIntegrationTest extends PostgresTestBase {

    private static final String APP = "http://localhost:5173";

    @Autowired
    private ExternalLoginService externalLoginService;
    @Autowired
    private LoginHandoffService handoffService;
    @Autowired
    private RegistrationService registrationService;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void firstLoginWithVerifiedEmailCreatesThePersonWithoutPassword() {
        String email = unique("nova");
        UUID personId = externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub(), google(email, true));

        var person = personRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(person.getId()).isEqualTo(personId);
        assertThat(person.getPasswordHash()).isNull();
        assertThat(person.getName()).isEqualTo("Pessoa Teste");
    }

    @Test
    void verifiedEmailLinksToTheExistingPersonAndPasswordKeepsWorking() throws Exception {
        String email = unique("existente");
        UUID existing = registrationService.register(email, "senha-forte-123").getId();

        UUID viaGoogle = externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub(), google(email.toUpperCase(), true));

        assertThat(viaGoogle).isEqualTo(existing);
        mockMvc.perform(post("/api/sessions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"senha-forte-123\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void laterLoginsFollowTheSubjectEvenIfTheEmailChanged() {
        String sub = sub();
        UUID first = externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub, google(unique("antes"), true));

        // E-mail trocado na conta Google (e nem verificado ainda): quem manda é o sub já ligado.
        UUID again = externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub, google(unique("depois"), false));

        assertThat(again).isEqualTo(first);
    }

    @Test
    void unverifiedEmailNeverLinksNorCreates() {
        String email = unique("nao-verificado");
        assertThatThrownBy(() -> externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub(), google(email, false)))
                .isInstanceOf(ExternalEmailNotVerifiedException.class);
        assertThat(personRepository.findByEmailIgnoreCase(email)).isEmpty();
    }

    @Test
    void microsoftEmailCountsOnlyWithXmsEdov() {
        // nOAuth: sem a afirmação do Entra, um e-mail de outra pessoa não pode tomar a conta dela.
        String victim = unique("vitima");
        registrationService.register(victim, "senha-forte-123");
        Map<String, Object> withoutEdov = claims(victim);

        assertThatThrownBy(() -> externalLoginService.resolvePerson(ExternalProvider.MICROSOFT, sub(), withoutEdov))
                .isInstanceOf(ExternalEmailNotVerifiedException.class);

        Map<String, Object> withEdov = claims(unique("ms"));
        withEdov.put("xms_edov", true);
        assertThat(externalLoginService.resolvePerson(ExternalProvider.MICROSOFT, sub(), withEdov)).isNotNull();
    }

    @Test
    void personWithoutPasswordCannotUsePasswordLogin() throws Exception {
        String email = unique("so-google");
        externalLoginService.resolvePerson(ExternalProvider.GOOGLE, sub(), google(email, true));

        mockMvc.perform(post("/api/sessions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"qualquer-coisa\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));
    }

    @Test
    void providerReturnRedirectsWithACodeThatOpensOneSessionOnlyOnce() throws Exception {
        var response = new MockHttpServletResponse();
        var request = new MockHttpServletRequest();
        request.getSession(true);

        OAuthLoginConfig.onSuccess(externalLoginService, handoffService, APP)
                .onAuthenticationSuccess(request, response, googleLogin(unique("retorno"), true));

        assertThat(response.getRedirectedUrl()).startsWith(APP + "/entrar/retorno?code=");
        assertThat(request.getSession(false)).as("a sessão HTTP do OAuth morre no retorno").isNull();
        String code = UriComponentsBuilder.fromUriString(response.getRedirectedUrl()).build()
                .getQueryParams().getFirst("code");

        mockMvc.perform(post("/api/sessions/handoff").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());

        mockMvc.perform(post("/api/sessions/handoff").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("O login expirou. Entre de novo."));
    }

    @Test
    void providerReturnWithUnverifiedEmailGoesBackToLoginWithAReason() throws Exception {
        var response = new MockHttpServletResponse();

        OAuthLoginConfig.onSuccess(externalLoginService, handoffService, APP)
                .onAuthenticationSuccess(new MockHttpServletRequest(), response, googleLogin(unique("x"), false));

        assertThat(response.getRedirectedUrl()).isEqualTo(APP + "/entrar?erro=email-nao-verificado");
    }

    @Test
    void unknownCodeIsRejected() throws Exception {
        mockMvc.perform(post("/api/sessions/handoff").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"inventado\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void providersListIsPublicAndEmptyWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/sessions/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providers").isEmpty());
    }

    private static OAuth2AuthenticationToken googleLogin(String email, boolean verified) {
        Map<String, Object> claims = google(email, verified);
        claims.put("sub", sub());
        claims.put("iss", "https://accounts.google.com");
        var idToken = new OidcIdToken("token", Instant.now(), Instant.now().plusSeconds(60), claims);
        var user = new DefaultOidcUser(List.of(), idToken);
        return new OAuth2AuthenticationToken(user, List.of(), "google");
    }

    private static Map<String, Object> google(String email, boolean verified) {
        Map<String, Object> c = claims(email);
        c.put("email_verified", verified);
        return c;
    }

    private static Map<String, Object> claims(String email) {
        Map<String, Object> c = new HashMap<>();
        c.put("email", email);
        c.put("name", "Pessoa Teste");
        return c;
    }

    private static String sub() {
        return UUID.randomUUID().toString();
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@exemplo.com";
    }
}
