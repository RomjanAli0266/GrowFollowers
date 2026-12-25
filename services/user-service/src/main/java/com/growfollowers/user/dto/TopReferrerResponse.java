
package com.growfollowers.user.dto;

public class TopReferrerResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String referralCode;
    private Long successfulReferrals;

    public TopReferrerResponse() {
    }

    public TopReferrerResponse(
            Long userId,
            String fullName,
            String email,
            String referralCode,
            Long successfulReferrals) {

        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.referralCode = referralCode;
        this.successfulReferrals = successfulReferrals;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getReferralCode() {
        return referralCode;
    }

    public void setReferralCode(String referralCode) {
        this.referralCode = referralCode;
    }

    public Long getSuccessfulReferrals() {
        return successfulReferrals;
    }

    public void setSuccessfulReferrals(Long successfulReferrals) {
        this.successfulReferrals = successfulReferrals;
    }
}
