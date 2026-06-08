package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.model.OutboxEmail;
import com.linhnh35.clockticking.model.OutboxEmail.Status;
import com.linhnh35.clockticking.repository.OutboxEmailRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailOutboxPollerTest {

    @Mock private OutboxEmailRepository outboxEmailRepository;
    @Mock private MailService mailService;

    @InjectMocks private EmailOutboxPoller poller;

    private OutboxEmail pendingEmail() {
        var e = new OutboxEmail();
        e.setRecipient("user@example.com");
        e.setSubject("Subject");
        e.setBody("Body");
        return e;
    }

    @Test
    void poll_success_marksAllSentAndSavesAll() {
        var e1 = pendingEmail();
        var e2 = pendingEmail();
        when(outboxEmailRepository.findByStatusOrderByCreatedAtAsc(eq(Status.PENDING), any(Pageable.class)))
                .thenReturn(List.of(e1, e2));

        poller.poll();

        verify(mailService).sendBatch(List.of(e1, e2));
        assertThat(e1.getStatus()).isEqualTo(Status.SENT);
        assertThat(e1.getProcessedAt()).isNotNull();
        assertThat(e2.getStatus()).isEqualTo(Status.SENT);
        assertThat(e2.getProcessedAt()).isNotNull();
        verify(outboxEmailRepository).saveAll(List.of(e1, e2));
    }

    @Test
    void poll_failure_incrementsRetryCountAndStaysPending() {
        var e = pendingEmail();
        when(outboxEmailRepository.findByStatusOrderByCreatedAtAsc(eq(Status.PENDING), any(Pageable.class)))
                .thenReturn(List.of(e));
        doThrow(new RuntimeException("network error")).when(mailService).sendBatch(any());

        poller.poll();

        assertThat(e.getStatus()).isEqualTo(Status.PENDING);
        assertThat(e.getRetryCount()).isEqualTo(1);
        assertThat(e.getLastError()).contains("network error");
        assertThat(e.getProcessedAt()).isNull();
        verify(outboxEmailRepository).saveAll(any());
    }

    @Test
    void poll_failureAtMaxRetries_marksFailedAndSetsProcessedAt() {
        var e = pendingEmail();
        e.setRetryCount(2);
        when(outboxEmailRepository.findByStatusOrderByCreatedAtAsc(eq(Status.PENDING), any(Pageable.class)))
                .thenReturn(List.of(e));
        doThrow(new RuntimeException("still broken")).when(mailService).sendBatch(any());

        poller.poll();

        assertThat(e.getStatus()).isEqualTo(Status.FAILED);
        assertThat(e.getRetryCount()).isEqualTo(3);
        assertThat(e.getProcessedAt()).isNotNull();
        verify(outboxEmailRepository).saveAll(any());
    }

    @Test
    void poll_noPendingEmails_doesNotCallSendBatch() {
        when(outboxEmailRepository.findByStatusOrderByCreatedAtAsc(eq(Status.PENDING), any(Pageable.class)))
                .thenReturn(List.of());

        poller.poll();

        verifyNoInteractions(mailService);
        verify(outboxEmailRepository, never()).saveAll(any());
    }
}
