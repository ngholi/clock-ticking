package com.linhnh35.clockticking.dto;

import java.time.LocalDateTime;

public record UpdateCountdownRequest(
        String title,
        LocalDateTime targetDatetime,
        String timezone,
        String description,
        String theme,
        String editToken
) {}
