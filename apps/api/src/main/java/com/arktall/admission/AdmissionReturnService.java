package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.company.CompanyService;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.events.DomainEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Conferência item a item com devolução em lote (DEC-RH-91, DEC-RH-110). O RH marca "devolver" com o motivo enquanto
 * confere; nada muda para a pessoa até ele enviar o lote. O lote devolve tudo de uma vez, grava um evento
 * {@code AdmissionItemsReturned} (o e-mail pela conta da empresa será consumidor dele) e a mensagem pronta para o RH
 * copiar sai daqui, a mesma que o e-mail usará.
 */
@Service
public class AdmissionReturnService {

    static final String BRAND_COLOR = "#5b4bdb";

    private final AdmissionAccess access;
    private final AdmissionRepository admissionRepository;
    private final AdmissionItemRepository itemRepository;
    private final AuditService auditService;
    private final DomainEventPublisher events;
    private final CompanyService companies;
    private final String appBaseUrl;
    private final TemplateEngine mail;

    public AdmissionReturnService(AdmissionAccess access, AdmissionRepository admissionRepository,
                                  AdmissionItemRepository itemRepository,
                                  AuditService auditService,
                                  DomainEventPublisher events, CompanyService companies,
                                  @Value("${arktall.app.base-url}") String appBaseUrl) {
        this.access = access;
        this.admissionRepository = admissionRepository;
        this.itemRepository = itemRepository;
        this.auditService = auditService;
        this.events = events;
        this.companies = companies;
        this.appBaseUrl = appBaseUrl;
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/mail/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        this.mail = new TemplateEngine();
        this.mail.setTemplateResolver(resolver);
    }

    @Transactional
    public void mark(CompanyContext hr, UUID admissionId, UUID itemId, String comment) {
        AdmissionService.requireText(comment, "Escreva o que precisa ser corrigido.");
        Admission admission = reviewable(hr, admissionId);
        AdmissionItem item = access.item(admission, itemId);
        item.markReturn(comment.strip(), Instant.now());
        itemRepository.save(item);
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.MARK_RETURN,
                AdmissionService.ENTITY, admission.getId(), Map.of("itemId", item.getId(), "comment", comment.strip()));
    }

    @Transactional
    public void unmark(CompanyContext hr, UUID admissionId, UUID itemId) {
        Admission admission = reviewable(hr, admissionId);
        AdmissionItem item = access.item(admission, itemId);
        item.clearReturnDraft();
        itemRepository.save(item);
    }

    /** Envia o lote: todos os itens marcados viram "devolvido" de uma vez, com um evento só. */
    @Transactional
    public int sendBatch(CompanyContext hr, UUID admissionId) {
        Admission admission = reviewable(hr, admissionId);
        List<AdmissionItem> marked = itemRepository.findByAdmissionId(admission.getId()).stream()
                .filter(i -> i.getReturnDraft() != null).toList();
        if (marked.isEmpty()) {
            throw new AdmissionRuleException("Nenhum item marcado para devolver.");
        }
        Instant now = Instant.now();
        marked.forEach(item -> {
            item.returnWith(item.getReturnDraft(), hr.membership().getId(), now);
            itemRepository.save(item);
        });
        // Enquanto a pessoa ainda preenche, a admissão continua com ela; depois do envio final, volta para ela.
        if (admission.getStatus() != AdmissionStatus.AWAITING_ADMITTEE) {
            admission.apply(AdmissionAction.RETURN_ITEM, now);
            admissionRepository.save(admission);
        }
        List<String> ids = marked.stream().map(i -> i.getId().toString()).toList();
        events.publish(hr.companyId(), AdmissionEvents.ITEMS_RETURNED, AdmissionEvents.AGGREGATE, admission.getId(),
                Map.<String, Object>of("admissionId", admission.getId().toString(), "itemIds", ids,
                        "membershipId", String.valueOf(admission.getMembershipId())));
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.RETURN_BATCH,
                AdmissionService.ENTITY, admission.getId(), Map.of("itemIds", ids));
        return marked.size();
    }

    /** A mensagem do último lote (ou do que está devolvido agora): assunto, HTML e texto simples. */
    @Transactional(readOnly = true)
    public Message message(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        long returned = itemRepository.findByAdmissionId(admission.getId()).stream()
                .filter(i -> i.getStatus() == ItemStatus.RETURNED).count();
        if (returned == 0) {
            throw new AdmissionRuleException("Não há itens devolvidos para avisar.");
        }
        var company = companies.findById(admission.getCompanyId());
        String name = company.getTradeName() == null || company.getTradeName().isBlank() ? company.getLegalName()
                : company.getTradeName();
        return render(name, admission, (int) returned);
    }

    Message render(String companyName, Admission admission, int count) {
        String firstName = admission.getInviteeName().strip().split("\\s+")[0];
        String subject = companyName + ": " + (count == 1 ? "1 item da sua admissão precisa de ajuste"
                : count + " itens da sua admissão precisam de ajuste");
        String body = count == 1
                ? "O RH conferiu o que você enviou e 1 item precisa ser corrigido. Entre no Arktall para ver o que mudar e reenviar."
                : "O RH conferiu o que você enviou e " + count + " itens precisam ser corrigidos. Entre no Arktall "
                + "para ver o que mudar em cada um e reenviar.";
        String link = appBaseUrl + "/c/" + admission.getCompanyId() + "/admissao";
        Context context = new Context();
        context.setVariables(Map.<String, Object>of("subject", subject, "companyName", companyName, "greeting", "Olá, " + firstName + "!",
                "body", body, "button", "Ver o que corrigir", "link", link, "brandColor", BRAND_COLOR));
        String html = mail.process("items-returned", context);
        String text = "Olá, " + firstName + "!\n\n" + body + "\n\n" + link + "\n\n" + companyName;
        return new Message(subject, html, text, count);
    }

    private Admission reviewable(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        if (!AdmissionStateMachine.canReview(admission.getStatus())) {
            throw new InvalidTransitionException("A admissão não está em conferência.");
        }
        return admission;
    }

    public record Message(String subject, String html, String text, int count) {
    }
}
