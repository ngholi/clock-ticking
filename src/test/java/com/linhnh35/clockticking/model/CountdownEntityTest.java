package com.linhnh35.clockticking.model;

import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CountdownEntityTest {

    @Test
    void onCreate_setsCreatedAtAndUpdatedAt() {
        var countdown = new Countdown();
        assertThat(countdown.getCreatedAt()).isNull();
        assertThat(countdown.getUpdatedAt()).isNull();

        countdown.onCreate();

        assertThat(countdown.getCreatedAt()).isNotNull();
        assertThat(countdown.getUpdatedAt()).isNotNull();
    }

    @Test
    void onUpdate_setsUpdatedAtWithoutChangingCreatedAt() {
        var countdown = new Countdown();
        countdown.onCreate();
        var originalCreatedAt = countdown.getCreatedAt();

        countdown.onUpdate();

        assertThat(countdown.getUpdatedAt()).isNotNull();
        assertThat(countdown.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void customLinks_setAndGet_returnsTypedList() {
        var countdown = new Countdown();
        var links = List.of(new LinkDto("Buy tickets", "https://example.com/tickets"));

        countdown.setCustomLinks(links);

        assertThat(countdown.getCustomLinks()).hasSize(1);
        assertThat(countdown.getCustomLinks().get(0).label()).isEqualTo("Buy tickets");
        assertThat(countdown.getCustomLinks().get(0).url()).isEqualTo("https://example.com/tickets");
    }

    @Test
    void socialLinks_setAndGet_returnsTypedRecord() {
        var countdown = new Countdown();
        var social = new SocialLinksDto("https://x.com/user", "https://instagram.com/user", null, null, null);

        countdown.setSocialLinks(social);

        assertThat(countdown.getSocialLinks().twitter()).isEqualTo("https://x.com/user");
        assertThat(countdown.getSocialLinks().instagram()).isEqualTo("https://instagram.com/user");
        assertThat(countdown.getSocialLinks().facebook()).isNull();
        assertThat(countdown.getSocialLinks().youtube()).isNull();
        assertThat(countdown.getSocialLinks().tiktok()).isNull();
    }

    @Test
    void customLinks_setNull_returnsNull() {
        var countdown = new Countdown();
        countdown.setCustomLinks(List.of(new LinkDto("Old", "https://old.com")));

        countdown.setCustomLinks(null);

        assertThat(countdown.getCustomLinks()).isNull();
    }
}
