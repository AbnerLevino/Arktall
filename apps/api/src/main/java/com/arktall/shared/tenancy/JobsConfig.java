package com.arktall.shared.tenancy;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga as rotinas agendadas ({@code @Scheduled}). Desligável por {@code arktall.jobs.enabled=false} — os testes
 * desligam e chamam as rotinas diretamente, para não concorrer com o próprio teste.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "arktall.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class JobsConfig {
}
