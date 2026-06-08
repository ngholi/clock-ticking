package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.model.OutboxEmail;
import com.linhnh35.clockticking.model.OutboxEmail.Status;
import com.linhnh35.clockticking.repository.OutboxEmailRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class EmailOutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(EmailOutboxPoller.class);
    private static final int BATCH_SIZE = 100;
    private static final int MAX_RETRIES = 3;

    private final OutboxEmailRepository outboxEmailRepository;
    private final MailService mailService;

    public EmailOutboxPoller(OutboxEmailRepository outboxEmailRepository, MailService mailService) {
        this.outboxEmailRepository = outboxEmailRepository;
        this.mailService = mailService;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:10000}")
    @SchedulerLock(name = "emailOutboxPoller", lockAtMostFor = "PT30S", lockAtLeastFor = "PT5S")
    @Transactional
    public void poll() {
        List<OutboxEmail> pending = outboxEmailRepository.findByStatusOrderByCreatedAtAsc(
                Status.PENDING, PageRequest.of(0, BATCH_SIZE));
        if (pending.isEmpty()) return;

        try {
            mailService.sendBatch(pending);
            var now = Instant.now();
            pending.forEach(e -> {
                e.setStatus(Status.SENT);
                e.setProcessedAt(now);
            });
            log.info("Sent batch of {} emails", pending.size());
        } catch (Exception ex) {
            var err = ex.getMessage();
            if (err != null && err.length() > 500) err = err.substring(0, 500);
            var now = Instant.now();
            for (OutboxEmail e : pending) {
                e.setRetryCount(e.getRetryCount() + 1);
                e.setLastError(err);
                if (e.getRetryCount() >= MAX_RETRIES) {
                    e.setStatus(Status.FAILED);
                    e.setProcessedAt(now);
                    log.error("Outbox email {} permanently failed after {} attempts", e.getId(), e.getRetryCount());
                } else {
                    log.warn("Batch send failed (attempt {}), will retry: {}", e.getRetryCount(), err);
                }
            }
        }
        outboxEmailRepository.saveAll(pending);
    }
}
