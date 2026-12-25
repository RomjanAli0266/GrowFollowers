package com.growfollowers.user.dto;

public class MonthlyAcquisitionResponse {

    private int year;
    private int month;
    private String source;
    private long registrations;

    public MonthlyAcquisitionResponse() {
    }

    public MonthlyAcquisitionResponse(
            int year,
            int month,
            String source,
            long registrations) {
        this.year = year;
        this.month = month;
        this.source = source;
        this.registrations = registrations;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public long getRegistrations() {
        return registrations;
    }

    public void setRegistrations(long registrations) {
        this.registrations = registrations;
    }
}