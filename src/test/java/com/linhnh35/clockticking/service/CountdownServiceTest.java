package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import com.linhnh35.clockticking.dto.UpdateCountdownRequest;
import com.linhnh35.clockticking.mapper.CountdownMapper;
import com.linhnh35.clockticking.mapper.CountdownMapperImpl;
import com.linhnh35.clockticking.model.Countdown;
import com.linhnh35.clockticking.model.CustomLink;
import com.linhnh35.clockticking.model.SocialLinks;
import com.linhnh35.clockticking.model.User;
import com.linhnh35.clockticking.repository.CountdownRepository;
import com.linhnh35.clockticking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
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

    @Mock
    private UserRepository userRepository;

    @Spy
    private CountdownMapper countdownMapper = new CountdownMapperImpl();

    @InjectMocks
    private CountdownService countdownService;

    @Test
    void create_allFields_returnsMappedResponse() {
        var request = new CreateCountdownRequest(
                "My Wedding",
                LocalDateTime.parse("2027-09-15T14:00:00"),
                "Asia/Ho_Chi_Minh",
                "Come celebrate with us!",
                "gradient-sunset",
                null, null
        );
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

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
        var request = new CreateCountdownRequest("Launch Day", LocalDateTime.parse("2027-01-01T00:00:00"), null, null, "minimal-light", null, null);
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

        assertThat(response.timezone()).isEqualTo("UTC");
    }

    @Test
    void create_nullTheme_defaultsToDusk() {
        var request = new CreateCountdownRequest("Launch Day", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null, null, null);
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

        assertThat(response.theme()).isEqualTo("dusk");
    }

    @Test
    void create_slugCollision_retriesUntilUnique() {
        var request = new CreateCountdownRequest("Title", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null, null, null);
        when(countdownRepository.existsByPublicSlug(anyString()))
                .thenReturn(true)   // first attempt: taken
                .thenReturn(false); // second attempt: available
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        countdownService.create(request, null);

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

    // ── getForEdit ──────────────────────────────────────────────────────────

    @Test
    void getForEdit_validToken_returnsResponseWithEditToken() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        var response = countdownService.getForEdit("abc12345", TOKEN, null);

        assertThat(response.publicSlug()).isEqualTo("abc12345");
        assertThat(response.editToken()).isEqualTo(TOKEN);
    }

    @Test
    void getForEdit_notFound_throws404() {
        when(countdownRepository.findByPublicSlug("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countdownService.getForEdit("missing", TOKEN, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void getForEdit_invalidToken_throws403() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        assertThatThrownBy(() -> countdownService.getForEdit("abc12345", "wrong-token", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    @Test
    void getForEdit_nullToken_throws403() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        assertThatThrownBy(() -> countdownService.getForEdit("abc12345", null, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    // ── update ──────────────────────────────────────────────────────────────

    @Test
    void update_validToken_updatesAllFields() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new UpdateCountdownRequest(
                "Updated Title",
                LocalDateTime.parse("2027-12-31T23:59:00"),
                "Asia/Ho_Chi_Minh",
                "Updated description",
                "gradient-ocean",
                TOKEN,
                null, null
        );
        var response = countdownService.update("abc12345", request, null);

        assertThat(response.title()).isEqualTo("Updated Title");
        assertThat(response.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(response.description()).isEqualTo("Updated description");
        assertThat(response.theme()).isEqualTo("gradient-ocean");
        assertThat(response.editToken()).isEqualTo(TOKEN);
        assertThat(response.targetDatetime()).isNotNull();
    }

    @Test
    void update_nullTheme_preservesExistingTheme() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new UpdateCountdownRequest(
                "New Title", LocalDateTime.parse("2027-12-31T23:59:00"), "UTC", null, null, TOKEN, null, null
        );
        var response = countdownService.update("abc12345", request, null);

        assertThat(response.theme()).isEqualTo("minimal-light");
    }

    @Test
    void update_notFound_throws404() {
        when(countdownRepository.findByPublicSlug("missing")).thenReturn(Optional.empty());

        var request = new UpdateCountdownRequest(
                "Title", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null, TOKEN, null, null
        );
        assertThatThrownBy(() -> countdownService.update("missing", request, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void update_invalidToken_throws403() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        var request = new UpdateCountdownRequest(
                "Title", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null, "wrong-token", null, null
        );
        assertThatThrownBy(() -> countdownService.update("abc12345", request, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    @Test
    void update_ownerJwt_updatesWithoutEditToken() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(42L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(userWithId(42L)));

        var request = new UpdateCountdownRequest(
                "Owner Update", LocalDateTime.parse("2027-12-31T23:59:00"), "UTC", null, null, null, null, null
        );
        var response = countdownService.update("abc12345", request, "owner@example.com");

        assertThat(response.title()).isEqualTo("Owner Update");
        assertThat(response.editToken()).isNull();
    }

    @Test
    void update_jwtButNotOwner_throws403() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(99L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(userRepository.findByEmail("other@example.com")).thenReturn(Optional.of(userWithId(42L)));

        var request = new UpdateCountdownRequest(
                "Title", LocalDateTime.parse("2027-01-01T00:00:00"), "UTC", null, null, null, null, null
        );
        assertThatThrownBy(() -> countdownService.update("abc12345", request, "other@example.com"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    // ── delete ──────────────────────────────────────────────────────────────

    @Test
    void delete_validToken_deletesCountdown() {
        var countdown = buildCountdown("abc12345");
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));

        countdownService.delete("abc12345", TOKEN, null);

        verify(countdownRepository).delete(countdown);
    }

    @Test
    void delete_notFound_throws404() {
        when(countdownRepository.findByPublicSlug("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countdownService.delete("missing", TOKEN, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void delete_invalidToken_throws403() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));

        assertThatThrownBy(() -> countdownService.delete("abc12345", "wrong-token", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    @Test
    void delete_ownerJwt_deletesCountdown() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(42L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(userWithId(42L)));

        countdownService.delete("abc12345", null, "owner@example.com");

        verify(countdownRepository).delete(countdown);
    }

    @Test
    void delete_jwtButNotOwner_throws403() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(99L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(userRepository.findByEmail("other@example.com")).thenReturn(Optional.of(userWithId(42L)));

        assertThatThrownBy(() -> countdownService.delete("abc12345", null, "other@example.com"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    // ── listByOwner ─────────────────────────────────────────────────────────

    @Test
    void listByOwner_returnsOwnersCountdownsOrderedByTargetDate() {
        var user = userWithId(42L);
        var c1 = buildCountdown("slug1");
        var c2 = buildCountdown("slug2");
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(user));
        when(countdownRepository.findByOwnerIdOrderByTargetDatetimeAsc(42L)).thenReturn(List.of(c1, c2));

        var result = countdownService.listByOwner("owner@example.com");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).publicSlug()).isEqualTo("slug1");
        assertThat(result.get(0).editToken()).isNull();
        assertThat(result.get(1).publicSlug()).isEqualTo("slug2");
    }

    @Test
    void listByOwner_userNotFound_throws401() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countdownService.listByOwner("ghost@example.com"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(401));
    }

    // ── customLinks / socialLinks ────────────────────────────────────────────

    @Test
    void create_withCustomLinks_returnsLinksInResponse() {
        var links = List.of(
                new LinkDto("Buy tickets", "https://example.com/tickets"),
                new LinkDto("RSVP", "https://example.com/rsvp")
        );
        var request = new CreateCountdownRequest(
                "Concert", LocalDateTime.parse("2027-06-01T20:00:00"), "UTC", null, null,
                links, null
        );
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

        assertThat(response.customLinks()).hasSize(2);
        assertThat(response.customLinks().get(0).label()).isEqualTo("Buy tickets");
        assertThat(response.customLinks().get(0).url()).isEqualTo("https://example.com/tickets");
        assertThat(response.customLinks().get(1).label()).isEqualTo("RSVP");
    }

    @Test
    void create_withSocialLinks_returnsSocialLinksInResponse() {
        var social = new SocialLinksDto("https://x.com/user", "https://instagram.com/user", null, null, null);
        var request = new CreateCountdownRequest(
                "Concert", LocalDateTime.parse("2027-06-01T20:00:00"), "UTC", null, null,
                null, social
        );
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

        assertThat(response.socialLinks()).isNotNull();
        assertThat(response.socialLinks().twitter()).isEqualTo("https://x.com/user");
        assertThat(response.socialLinks().instagram()).isEqualTo("https://instagram.com/user");
        assertThat(response.socialLinks().facebook()).isNull();
        assertThat(response.socialLinks().youtube()).isNull();
        assertThat(response.socialLinks().tiktok()).isNull();
    }

    @Test
    void create_nullCustomLinksAndSocialLinks_returnsNullInResponse() {
        var request = new CreateCountdownRequest(
                "Concert", LocalDateTime.parse("2027-06-01T20:00:00"), "UTC", null, null,
                null, null
        );
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = countdownService.create(request, null);

        assertThat(response.customLinks()).isNull();
        assertThat(response.socialLinks()).isNull();
    }

    @Test
    void update_withCustomLinks_updatesAndReturnsLinks() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var links = List.of(new LinkDto("Event page", "https://event.example.com"));
        var request = new UpdateCountdownRequest(
                "Updated", LocalDateTime.parse("2027-12-31T23:59:00"), "UTC", null, null, TOKEN,
                links, null
        );

        var response = countdownService.update("abc12345", request, null);

        assertThat(response.customLinks()).hasSize(1);
        assertThat(response.customLinks().get(0).label()).isEqualTo("Event page");
        assertThat(response.customLinks().get(0).url()).isEqualTo("https://event.example.com");
    }

    @Test
    void update_withSocialLinks_updatesAndReturnsSocialLinks() {
        when(countdownRepository.findByPublicSlug("abc12345"))
                .thenReturn(Optional.of(buildCountdown("abc12345")));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var social = new SocialLinksDto(null, null, null, "https://youtube.com/@channel", null);
        var request = new UpdateCountdownRequest(
                "Updated", LocalDateTime.parse("2027-12-31T23:59:00"), "UTC", null, null, TOKEN,
                null, social
        );

        var response = countdownService.update("abc12345", request, null);

        assertThat(response.socialLinks().youtube()).isEqualTo("https://youtube.com/@channel");
        assertThat(response.socialLinks().twitter()).isNull();
    }

    @Test
    void update_withNullCustomLinks_clearsExistingLinks() {
        var countdown = buildCountdown("abc12345");
        countdown.setCustomLinks(List.of(new CustomLink("Old link", "https://old.example.com")));
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new UpdateCountdownRequest(
                "Updated", LocalDateTime.parse("2027-12-31T23:59:00"), "UTC", null, null, TOKEN,
                null, null
        );

        var response = countdownService.update("abc12345", request, null);

        assertThat(response.customLinks()).isNull();
    }

    @Test
    void getBySlug_entityWithCustomLinksAndSocialLinks_returnsBothFields() {
        var countdown = buildCountdown("abc12345");
        countdown.setCustomLinks(List.of(new CustomLink("Event page", "https://event.com")));
        countdown.setSocialLinks(new SocialLinks(null, "https://instagram.com/event", null, null, null));
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));

        var response = countdownService.getBySlug("abc12345");

        assertThat(response.customLinks()).hasSize(1);
        assertThat(response.customLinks().get(0).label()).isEqualTo("Event page");
        assertThat(response.socialLinks().instagram()).isEqualTo("https://instagram.com/event");
        assertThat(response.socialLinks().twitter()).isNull();
    }

    @Test
    void getForEdit_entityWithCustomLinks_returnsLinksWithEditToken() {
        var countdown = buildCountdown("abc12345");
        countdown.setCustomLinks(List.of(new CustomLink("Venue", "https://venue.example.com")));
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));

        var response = countdownService.getForEdit("abc12345", TOKEN, null);

        assertThat(response.editToken()).isEqualTo(TOKEN);
        assertThat(response.customLinks()).hasSize(1);
        assertThat(response.customLinks().get(0).label()).isEqualTo("Venue");
    }

    @Test
    void create_withOwnerEmail_setsOwnerIdAndNoEditToken() {
        var request = new CreateCountdownRequest("Owner Event", LocalDateTime.parse("2027-06-01T10:00:00"),
                "UTC", null, "dusk", null, null);
        when(countdownRepository.existsByPublicSlug(anyString())).thenReturn(false);
        when(countdownRepository.save(any(Countdown.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(userWithId(42L)));

        var response = countdownService.create(request, "owner@example.com");

        assertThat(response.editToken()).isNull();
        assertThat(response.title()).isEqualTo("Owner Event");
    }

    @Test
    void getForEdit_withOwnerEmail_returnsCountdownWithoutEditToken() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(42L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(userWithId(42L)));

        var response = countdownService.getForEdit("abc12345", null, "owner@example.com");

        assertThat(response.publicSlug()).isEqualTo("abc12345");
        assertThat(response.editToken()).isNull();
    }

    @Test
    void getForEdit_ownerEmailButNotOwner_throws403() {
        var countdown = buildCountdown("abc12345");
        countdown.setOwnerId(99L);
        when(countdownRepository.findByPublicSlug("abc12345")).thenReturn(Optional.of(countdown));
        when(userRepository.findByEmail("other@example.com")).thenReturn(Optional.of(userWithId(42L)));

        assertThatThrownBy(() -> countdownService.getForEdit("abc12345", null, "other@example.com"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    static final String TOKEN = "a".repeat(64);

    private Countdown buildCountdown(String slug) {
        var c = new Countdown();
        c.setPublicSlug(slug);
        c.setEditToken(TOKEN);
        c.setTitle("My Countdown");
        c.setTargetDatetime(Instant.now().plusSeconds(86400));
        c.setTimezone("UTC");
        c.setTheme("minimal-light");
        return c;
    }

    private User userWithId(Long id) {
        var user = new User();
        user.setId(id);
        user.setEmail("owner@example.com");
        user.setEmailVerified(true);
        return user;
    }
}
