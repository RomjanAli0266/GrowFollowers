package com.growfollowers.user.dto;

import java.time.LocalDate;

public class RegistrationTrendResponse {

    private LocalDate date;
    private long registrations;

    public RegistrationTrendResponse(
            LocalDate date,
            long registrations) {
        this.date = date;
        this.registrations = registrations;
    }

    public LocalDate getDate() {
        return date;
    }

    public long getRegistrations() {
        return registrations;
    }
}