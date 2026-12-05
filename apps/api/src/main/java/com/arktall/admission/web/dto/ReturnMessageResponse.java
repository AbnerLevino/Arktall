package com.arktall.admission.web.dto;

/** Aviso de devolução pronto para copiar (DEC-RH-110); o e-mail futuro usa o mesmo conteúdo. */
public record ReturnMessageResponse(String subject, String html, String text, int count) {
}
