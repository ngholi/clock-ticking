package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.model.Countdown;
import com.linhnh35.clockticking.repository.CountdownRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CountdownServiceTest {

    @Mock
    private CountdownRepository countdownRepository;

    @InjectMocks
    private CountdownService countdownService;

    @Test
    void create_allFields_returnsMappedResponse() {
        var request = new CreateCountdownRequest(
                "My Wedding",
                LocalDateTime.parse("2027-09-15T14:00:00"),
                "Asia/Ho_Chi_Minh",
                "Come celebrate with us!",
                "gradient-sunset"
        );
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request);

        assertThat(response.title()).isEqualTo("My Wedding");
        assertThat(response.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(response.description()).isEqualTo("Come celebrate with us!");
        assertThat(response.theme()).isEqualTo("gradient-sunset");
        assertThat(response.publicSlug()).isNotNull().hasSize(8);
        assertThat(response.editToken()).isNotNull().hasSize(64);
        assertThat(response.targetDatetime()).isNotNull();
    }

    @Test
    void create_nullTimezone_defaultsToUTC() {
        var request = new CreateCountdownRequest("Launch Day", LocalDateTime.parse("2027-01-01T00:00:00"), null, null, "minimal-light");
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request);

        assertThat(response.timezone()).isEqualTo("UTC");
    }

    @Test
    void create_nullTheme_defaultsToMinimalLight() {
        var request = new CreateCountdownRequest("Launch Day", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null);
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request);

        assertThat(response.theme()).isEqualTo("minimal-light");
    }

    @Test
    void create_slugCollision_retriesUntilUnique() {
        var request = new CreateCountdownRequest("Title", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null);
        when(countdownRepository.existsByPublicSlug(anyString()))
                .thenReturn(true)   // first attempt: taken
                .thenReturn(false); // second attempt: available
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        countdownService.create(request);

        verify(countdownRepository, times(2)).existsByPublicSlug(anyString());
    }

    @Test
    void getBySlug_found_returnsResponseWithoutEditToken() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        var response = countdownService.getBySlug("abc12345");

        assertThat(response.publicSlug()).isEqualTo("abc12345");
        assertThat(response.editToken()).isNull();
    }

    @Test
    void getBySlug_notFound_throws404() {
        when(countdownRepository.findByPublicSlug("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countdownService.getBySlug("missing"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex ->
                        assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(404));
    }

    private Countdown buildCountdown(String slug) {
        var c = new Countdown();
        c.setPublicSlug(slug);
        c.setTitle("My Countdown");
        c.setTargetDatetime(Instant.now().plusSeconds(86400));
        c.setTimezone("UTC");
        c.setTheme("minimal-light");
        return c;
    }
}
