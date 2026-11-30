package com.arktall.core.document;

import com.arktall.shared.tenancy.CompanyScopedRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Rotina diária de retenção (A9): empresa por empresa, cada uma com o RLS dela (DEC-RH-68). O agendamento só roda
 * com o {@code JobsConfig} ligado; o bean existe sempre (os testes chamam {@link #run()} direto).
 */
@Component
public class RetentionJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);

    private final CompanyScopedRunner runner;
    private final RetentionService retentionService;

    public RetentionJob(CompanyScopedRunner runner, RetentionService retentionService) {
        this.runner = runner;
        this.retentionService = retentionService;
    }

    @Scheduled(cron = "${arktall.jobs.retention-cron:0 30 3 * * *}")
    public void run() {
        LocalDate today = LocalDate.now();
        int[] total = {0};
        runner.forEachCompany(companyId -> total[0] += runner.inCompany(companyId,
                () -> retentionService.markEligible(companyId, today)));
        log.info("Retenção: {} documento(s) ficaram elegíveis ao descarte hoje.", total[0]);
    }
}
