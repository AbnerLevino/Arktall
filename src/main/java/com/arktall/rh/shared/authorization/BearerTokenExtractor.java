package com.arktall.rh.shared.authorization;

import com.arktall.rh.identity.session.AccessTokenService;
import jakarta.servlet.http.HttpServletRequest;

import java.util.UUID;

final class BearerTokenExtractor {

    private static final String BEARER_PREFIX = "Bearer ";

    private BearerTokenExtractor() {
    }

    static UUID extractPersonId(HttpServletRequest request, AccessTokenService accessTokenService) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new MissingOrInvalidAccessTokenException();
        }
        try {
            return accessTokenService.parseSubject(header.substring(BEARER_PREFIX.length()));
        } catch (RuntimeException ex) {
            throw new MissingOrInvalidAccessTokenException();
        }
    }
}
