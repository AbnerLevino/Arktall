package com.arktall.shared.events;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findByProcessedAtIsNullAndNextAttemptAtLessThanEqualAndAttemptsLessThanOrderByOccurredAtAsc(
            Instant now, int maxAttempts, Limit limit);

    List<OutboxEvent> findByAggregateIdOrderByOccurredAtAsc(UUID aggregateId);

    List<OutboxEvent> findByEventTypeInOrderByOccurredAtDesc(List<String> eventTypes, Limit limit);
}
