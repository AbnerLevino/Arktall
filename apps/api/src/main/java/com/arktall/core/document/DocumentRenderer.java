package com.arktall.core.document;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/**
 * Modelo (XHTML com variáveis Thymeleaf) → PDF (DEC-RH-69 item 10). Motor Thymeleaf isolado, em modo XML: o
 * openhtmltopdf exige XHTML bem formado, e o modo XML recusa modelo mal formado em vez de gerar PDF quebrado.
 * Valores sempre por {@code th:text} (escapados). Os modelos vêm só da plataforma (migration); quando a empresa puder
 * editar os seus, restringir as expressões permitidas antes (risco de injeção de template).
 */
@Component
public class DocumentRenderer {

    private final TemplateEngine engine;

    public DocumentRenderer() {
        StringTemplateResolver resolver = new StringTemplateResolver();
        resolver.setTemplateMode(TemplateMode.XML);
        resolver.setCacheable(false);
        this.engine = new TemplateEngine();
        this.engine.setTemplateResolver(resolver);
    }

    public String renderHtml(String templateBody, Map<String, Object> variables) {
        Context context = new Context();
        context.setVariables(variables);
        return engine.process(templateBody, context);
    }

    public byte[] renderPdf(String templateBody, Map<String, Object> variables) {
        String html = renderHtml(templateBody, variables);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Falha ao gerar o PDF", ex);
        }
    }
}
