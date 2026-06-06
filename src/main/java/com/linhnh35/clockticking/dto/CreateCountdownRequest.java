package com.linhnh35.clockticking.dto;

public record CreateCountdownRequest(
        String title,
        String targetDatetime,
        String timezone,
        String description,
        String theme
) {}
