package com.arktall.core.document;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Modelo → HTML → PDF (A7), sem banco. */
class DocumentRendererTest {

    private final DocumentRenderer renderer = new DocumentRenderer();

    static final String TEMPLATE = """
            <html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/></head><body>
            <h1>Contrato</h1><p>Empregado(a): <b th:text="${employee.fullName}">nome</b> — São Paulo, ação.</p>
            </body></html>""";

    @Test
    void valuesAreEscapedAndThePdfIsGenerated() {
        Map<String, Object> vars = Map.of("employee", Map.of("fullName", "Beatriz <script>alert(1)</script>"));

        String html = renderer.renderHtml(TEMPLATE, vars);
        assertThat(html).contains("Beatriz &lt;script&gt;").doesNotContain("<script>");

        byte[] pdf = renderer.renderPdf(TEMPLATE, vars);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(500);
    }

    @Test
    void malformedTemplateIsRejectedInsteadOfProducingABrokenPdf() {
        assertThatThrownBy(() -> renderer.renderPdf("<html><body><p>sem fechar</body></html>", Map.of()))
                .isInstanceOf(RuntimeException.class);
    }
}
