package com.mymart.notification.service;

import com.mymart.notification.entity.ProcessedEvent;
import com.mymart.notification.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Idempotency guard for Kafka consumers. Events published after the envelope
 * change carry an {@code eventId}; consumers check {@link #isProcessed} before
 * handling and call {@link #markProcessed} only after the side effect succeeds,
 * so a failed delivery is still retried while redeliveries/DLT replays of an
 * already-handled event are skipped.
 *
 * <p>Events without an {@code eventId} (legacy payloads) are always processed —
 * there is no safe dedup key for them.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessedEventService {

    private final ProcessedEventRepository repository;

    @Transactional(readOnly = true)
    public boolean isProcessed(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return false;
        }
        return repository.existsById(eventId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessed(String topic, String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return;
        }
        try {
            repository.saveAndFlush(ProcessedEvent.builder()
                    .eventId(eventId)
                    .topic(topic)
                    .processedAt(LocalDateTime.now())
                    .build());
        } catch (DataIntegrityViolationException e) {
            // Concurrent duplicate delivery already recorded it - safe to ignore
            log.debug("Event {} already recorded as processed", eventId);
        }
    }
}
