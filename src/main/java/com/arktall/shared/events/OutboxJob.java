package com.arktall.shared.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Dispara o worker da outbox a cada poucos segundos (DEC-RH-68). */
@Component
@ConditionalOnProperty(name = "arktall.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxJob {

    private final OutboxProcessor processor;

    public OutboxJob(OutboxProcessor processor) {
        this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${arktall.jobs.outbox-delay-ms:5000}", initialDelay = 10_000)
    public void run() {
        processor.processAll();
    }
}
