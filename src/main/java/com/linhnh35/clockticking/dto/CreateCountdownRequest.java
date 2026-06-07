package com.linhnh35.clockticking.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CreateCountdownRequest(
        String title,
        LocalDateTime targetDatetime,
        String timezone,
        String description,
        String theme,
        List<LinkDto> customLinks,
        SocialLinksDto socialLinks
) {}
