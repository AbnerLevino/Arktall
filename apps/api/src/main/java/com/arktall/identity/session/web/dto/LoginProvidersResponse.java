package com.arktall.identity.session.web.dto;

import java.util.List;

/** Provedores de login externo configurados neste servidor (ex.: ["google", "microsoft"]). */
public record LoginProvidersResponse(List<String> providers) {
}
