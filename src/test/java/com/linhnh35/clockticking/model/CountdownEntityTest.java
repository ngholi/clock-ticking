package com.linhnh35.clockticking.model;

import org.junit.jupiter.api.Test;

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
}
