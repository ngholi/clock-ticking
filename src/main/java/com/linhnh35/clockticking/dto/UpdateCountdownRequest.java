package com.linhnh35.clockticking.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UpdateCountdownRequest(
        String title,
        LocalDateTime targetDatetime,
        String timezone,
        String description,
        String theme,
        String editToken,
        List<LinkDto> customLinks,
        SocialLinksDto socialLinks
) {}
