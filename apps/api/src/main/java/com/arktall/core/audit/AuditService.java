package com.arktall.core.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Grava a auditoria na mesma transação da ação (se a ação é desfeita, o registro some junto; se acontece, o
 * registro existe). IP e navegador vêm da requisição corrente, quando houver.
 */
@Service
public class AuditService {

    private final AuditRepository repository;

    public AuditService(AuditRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public AuditEntry record(UUID companyId, Actor actor, AuditAction action, String entityType, UUID entityId,
                             Map<String, ?> details) {
        Map<String, Object> clean = new LinkedHashMap<>();
        if (details != null) {
            details.forEach((key, value) -> {
                if (value != null) {
                    clean.put(key, value instanceof Number || value instanceof Boolean ? value : value.toString());
                }
            });
        }
        RequestInfo request = currentRequest();
        return repository.save(new AuditEntry(UUID.randomUUID(), companyId, actor.personId(), actor.membershipId(),
                action.name(), entityType, entityId, clean, request.ip(), request.userAgent(), Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<AuditEntry> trail(UUID companyId, String entityType, UUID entityId) {
        return repository.findByCompanyIdAndEntityTypeAndEntityIdOrderByOccurredAtAsc(companyId, entityType,
                entityId);
    }

    /** IP e navegador da requisição HTTP corrente (vazios em rotina agendada). */
    public static RequestInfo currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String userAgent = request.getHeader("User-Agent");
            return new RequestInfo(request.getRemoteAddr(),
                    userAgent == null ? null : userAgent.substring(0, Math.min(userAgent.length(), 300)));
        }
        return new RequestInfo(null, null);
    }

    public record RequestInfo(String ip, String userAgent) {
    }
}
