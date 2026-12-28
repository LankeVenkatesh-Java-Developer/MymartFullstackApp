package com.mymart.common.outbox;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Polls the local {@code outbox_events} table and publishes pending rows to
 * Kafka. Runs only in services that have both Kafka and the outbox repository
 * (i.e. services that opted in via {@code @EntityScan}/{@code @EnableJpaRepositories}
 * and a Flyway migration for the table).
 *
 * <p>Publish-then-mark: a row is stamped {@code publishedAt} only after Kafka
 * acknowledges the send, so a crash mid-batch simply republishes on the next
 * poll (consumers are idempotent via {@code eventId}).</p>
 */
@Slf4j
@Component
@ConditionalOnClass(KafkaTemplate.class)
public class OutboxRelay {

    private final ObjectProvider<OutboxEventRepository> repositoryProvider;
    private final ObjectProvider<KafkaTemplate<String, String>> kafkaTemplateProvider;

    public OutboxRelay(ObjectProvider<OutboxEventRepository> repositoryProvider,
                       ObjectProvider<KafkaTemplate<String, String>> kafkaTemplateProvider) {
        this.repositoryProvider = repositoryProvider;
        this.kafkaTemplateProvider = kafkaTemplateProvider;
    }

    @Scheduled(fixedDelayString = "${app.outbox.relay-delay-ms:2000}", initialDelay = 5000)
    @Transactional
    public void relay() {
        OutboxEventRepository repository = repositoryProvider.getIfAvailable();
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplateProvider.getIfAvailable();
        if (repository == null || kafkaTemplate == null) {
            return;
        }

        List<OutboxEvent> pending = repository.findTop100ByPublishedAtIsNullOrderByIdAsc();
        for (OutboxEvent event : pending) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), event.getPayload())
                        .get(10, TimeUnit.SECONDS);
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);
            } catch (Exception e) {
                event.setAttempts(event.getAttempts() + 1);
                event.setLastError(e.getMessage() != null
                        ? e.getMessage().substring(0, Math.min(e.getMessage().length(), 500)) : "unknown");
                log.warn("Outbox relay failed for event {} (attempt {}): {}",
                        event.getId(), event.getAttempts(), e.getMessage());
            }
        }
        if (!pending.isEmpty()) {
            repository.saveAll(pending);
        }
    }
}
