package com.linhnh35.clockticking.mapper;

import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import com.linhnh35.clockticking.model.CustomLink;
import com.linhnh35.clockticking.model.SocialLinks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CountdownMapperTest {

    private final CountdownMapper mapper = new CountdownMapperImpl();

    // ── CustomLink ↔ LinkDto ─────────────────────────────────────────────────

    @Test
    void toEntity_linkDto_mapsAllFields() {
        var dto = new LinkDto("Buy tickets", "https://example.com/tickets");

        var entity = mapper.toEntity(dto);

        assertThat(entity.label()).isEqualTo("Buy tickets");
        assertThat(entity.url()).isEqualTo("https://example.com/tickets");
    }

    @Test
    void toDto_customLink_mapsAllFields() {
        var entity = new CustomLink("RSVP", "https://example.com/rsvp");

        var dto = mapper.toDto(entity);

        assertThat(dto.label()).isEqualTo("RSVP");
        assertThat(dto.url()).isEqualTo("https://example.com/rsvp");
    }

    @Test
    void toEntity_nullLinkDto_returnsNull() {
        assertThat(mapper.toEntity((LinkDto) null)).isNull();
    }

    @Test
    void toEntity_linkDtoList_mapsAllElements() {
        var dtos = List.of(
                new LinkDto("Link 1", "https://one.example.com"),
                new LinkDto("Link 2", "https://two.example.com")
        );

        var entities = mapper.toEntity(dtos);

        assertThat(entities).hasSize(2);
        assertThat(entities.get(0).label()).isEqualTo("Link 1");
        assertThat(entities.get(1).label()).isEqualTo("Link 2");
    }

    @Test
    void toDto_customLinkList_mapsAllElements() {
        var entities = List.of(
                new CustomLink("Link 1", "https://one.example.com"),
                new CustomLink("Link 2", "https://two.example.com")
        );

        var dtos = mapper.toDto(entities);

        assertThat(dtos).hasSize(2);
        assertThat(dtos.get(0).label()).isEqualTo("Link 1");
        assertThat(dtos.get(1).label()).isEqualTo("Link 2");
    }

    @Test
    void toEntity_nullList_returnsNull() {
        assertThat(mapper.toEntity((List<LinkDto>) null)).isNull();
    }

    // ── SocialLinks ↔ SocialLinksDto ─────────────────────────────────────────

    @Test
    void toEntity_socialLinksDto_mapsAllFields() {
        var dto = new SocialLinksDto("https://x.com/user", "https://instagram.com/user",
                "https://facebook.com/user", null, null);

        var entity = mapper.toEntity(dto);

        assertThat(entity.twitter()).isEqualTo("https://x.com/user");
        assertThat(entity.instagram()).isEqualTo("https://instagram.com/user");
        assertThat(entity.facebook()).isEqualTo("https://facebook.com/user");
        assertThat(entity.youtube()).isNull();
        assertThat(entity.tiktok()).isNull();
    }

    @Test
    void toDto_socialLinks_mapsAllFields() {
        var entity = new SocialLinks(null, null, null, "https://youtube.com/@channel", "https://tiktok.com/@user");

        var dto = mapper.toDto(entity);

        assertThat(dto.twitter()).isNull();
        assertThat(dto.youtube()).isEqualTo("https://youtube.com/@channel");
        assertThat(dto.tiktok()).isEqualTo("https://tiktok.com/@user");
    }

    @Test
    void toEntity_nullSocialLinksDto_returnsNull() {
        assertThat(mapper.toEntity((SocialLinksDto) null)).isNull();
    }

    @Test
    void toDto_nullSocialLinks_returnsNull() {
        assertThat(mapper.toDto((SocialLinks) null)).isNull();
    }
}
