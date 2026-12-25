package com.growfollowers.user.dto;

public class AcquisitionSourceStatsResponse {

    private String source;
    private long registrations;
    private double percentage;

    public AcquisitionSourceStatsResponse() {
    }

    public AcquisitionSourceStatsResponse(
            String source,
            long registrations,
            double percentage) {
        this.source = source;
        this.registrations = registrations;
        this.percentage = percentage;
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

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }
}