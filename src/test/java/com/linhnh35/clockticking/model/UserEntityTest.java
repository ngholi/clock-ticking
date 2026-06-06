package com.linhnh35.clockticking.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserEntityTest {

    @Test
    void onCreate_setsCreatedAt() {
        var user = new User();
        assertThat(user.getCreatedAt()).isNull();

        user.onCreate();

        assertThat(user.getCreatedAt()).isNotNull();
    }
}
