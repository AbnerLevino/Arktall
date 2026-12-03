package com.arktall.shared.authorization;

import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** DEC-RH-80: a API nega por padrão; só as rotas de {@link PublicRoutes} passam sem token. */
class SecurityIntegrationTest extends PostgresTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void companyRouteWithoutTokenIsRejectedWithTheUsualErrorBody() throws Exception {
        mockMvc.perform(get("/api/companies/{id}/departments", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Token de acesso ausente ou inválido."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer isto-nao-e-um-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownRouteIsDeniedNotExposed() throws Exception {
        // Negar por padrão: rota que nem existe também exige token (não revela o que existe).
        mockMvc.perform(get("/api/rota-que-nao-existe")).andExpect(status().isUnauthorized());
    }

    @Test
    void publicRouteReachesTheController() throws Exception {
        // Login com credencial errada: quem responde é o controller (mensagem de credencial), não o filtro.
        mockMvc.perform(post("/api/sessions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ninguem@exemplo.com\",\"password\":\"senha-errada-123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));
    }

    @Test
    void healthIsPublicAndShowsNoDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }
}
