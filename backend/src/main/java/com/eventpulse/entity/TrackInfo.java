package com.eventpulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class TrackInfo {
    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 500)
    private String description;

    public TrackInfo() {}

    public TrackInfo(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
