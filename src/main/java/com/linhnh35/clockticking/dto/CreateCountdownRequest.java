package com.linhnh35.clockticking.dto;

import java.time.LocalDateTime;

public record CreateCountdownRequest(
        String title,
        LocalDateTime targetDatetime,
        String timezone,
        String description,
        String theme
) {}
