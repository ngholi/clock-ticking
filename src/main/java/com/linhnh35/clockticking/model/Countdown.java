package com.linhnh35.clockticking.model;

import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "countdown")
public class Countdown {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_slug", unique = true, nullable = false, length = 12)
    private String publicSlug;

    @Column(name = "edit_token", length = 64)
    private String editToken;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(name = "target_datetime", nullable = false)
    private Instant targetDatetime;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(length = 300)
    private String description;

    @Column(nullable = false, length = 50)
    private String theme = "dusk";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_links", columnDefinition = "jsonb")
    private List<LinkDto> customLinks;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "social_links", columnDefinition = "jsonb")
    private SocialLinksDto socialLinks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPublicSlug() { return publicSlug; }
    public void setPublicSlug(String publicSlug) { this.publicSlug = publicSlug; }

    public String getEditToken() { return editToken; }
    public void setEditToken(String editToken) { this.editToken = editToken; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Instant getTargetDatetime() { return targetDatetime; }
    public void setTargetDatetime(Instant targetDatetime) { this.targetDatetime = targetDatetime; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public List<LinkDto> getCustomLinks() { return customLinks; }
    public void setCustomLinks(List<LinkDto> customLinks) { this.customLinks = customLinks; }

    public SocialLinksDto getSocialLinks() { return socialLinks; }
    public void setSocialLinks(SocialLinksDto socialLinks) { this.socialLinks = socialLinks; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
