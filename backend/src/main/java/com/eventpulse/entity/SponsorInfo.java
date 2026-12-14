package com.eventpulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class SponsorInfo {
    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 60)
    private String tier;

    @Column(name = "website_url", length = 300)
    private String websiteUrl;

    public SponsorInfo() {}

    public SponsorInfo(String name, String tier, String websiteUrl) {
        this.name = name;
        this.tier = tier;
        this.websiteUrl = websiteUrl;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public String getWebsiteUrl() { return websiteUrl; }
    public void setWebsiteUrl(String websiteUrl) { this.websiteUrl = websiteUrl; }
}
