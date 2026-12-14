package com.eventpulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class SpeakerInfo {
    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 120)
    private String role;

    @Column(length = 120)
    private String company;

    @Column(length = 500)
    private String bio;

    public SpeakerInfo() {}

    public SpeakerInfo(String name, String role, String company, String bio) {
        this.name = name;
        this.role = role;
        this.company = company;
        this.bio = bio;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
