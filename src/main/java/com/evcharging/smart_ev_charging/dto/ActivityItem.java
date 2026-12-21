package com.evcharging.smart_ev_charging.dto;

import java.time.LocalDateTime;

public class ActivityItem {

    private String type;
    private String title;
    private String subtitle;
    private LocalDateTime timestamp;

    public ActivityItem() {
    }

    public ActivityItem(String type, String title, String subtitle, LocalDateTime timestamp) {
        this.type = type;
        this.title = title;
        this.subtitle = subtitle;
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
