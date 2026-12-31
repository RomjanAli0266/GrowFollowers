
package com.growfollowers.analytics.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "analytics_snapshots")
public class AnalyticsSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long socialAccountId;

    @Column(nullable = false, length = 30)
    private String platform;

    @Column(length = 30)
    private String source;

    // Nullable because some platforms do not provide every metric.
    private Long followers;

    private Long following;

    private Long totalPosts;

    private Long totalLikes;

    private Long totalComments;

    private Long totalShares;

    private Long totalEngagements;

    private Long totalViews;

    private Long totalReach;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    public AnalyticsSnapshot() {
    }

    // Existing constructor preserved for compatibility.
    public AnalyticsSnapshot(
            Long userId,
            Long socialAccountId,
            String platform,
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalViews) {

        this(
                userId,
                socialAccountId,
                platform,
                followers,
                following,
                totalPosts,
                totalLikes,
                totalComments,
                totalShares,
                null,
                totalViews
        );
    }

    // New constructor supporting totalEngagements.
    public AnalyticsSnapshot(
            Long userId,
            Long socialAccountId,
            String platform,
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalEngagements,
            Long totalViews) {

        this.userId = userId;
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.followers = followers;
        this.following = following;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
    }

    // New constructor supporting totalReach.
    public AnalyticsSnapshot(
            Long userId,
            Long socialAccountId,
            String platform,
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalEngagements,
            Long totalViews,
            Long totalReach) {

        this(
                userId,
                socialAccountId,
                platform,
                followers,
                following,
                totalPosts,
                totalLikes,
                totalComments,
                totalShares,
                totalEngagements,
                totalViews
        );

        this.totalReach = totalReach;
    }

    @PrePersist
    protected void onCreate() {
        if (recordedAt == null) {
            recordedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public void setSocialAccountId(Long socialAccountId) {
        this.socialAccountId = socialAccountId;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Long getFollowers() {
        return followers;
    }

    public void setFollowers(Long followers) {
        this.followers = followers;
    }

    public Long getFollowing() {
        return following;
    }

    public void setFollowing(Long following) {
        this.following = following;
    }

    public Long getTotalPosts() {
        return totalPosts;
    }

    public void setTotalPosts(Long totalPosts) {
        this.totalPosts = totalPosts;
    }

    public Long getTotalLikes() {
        return totalLikes;
    }

    public void setTotalLikes(Long totalLikes) {
        this.totalLikes = totalLikes;
    }

    public Long getTotalComments() {
        return totalComments;
    }

    public void setTotalComments(Long totalComments) {
        this.totalComments = totalComments;
    }

    public Long getTotalShares() {
        return totalShares;
    }

    public void setTotalShares(Long totalShares) {
        this.totalShares = totalShares;
    }

    public Long getTotalEngagements() {
        return totalEngagements;
    }

    public void setTotalEngagements(Long totalEngagements) {
        this.totalEngagements = totalEngagements;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public void setTotalViews(Long totalViews) {
        this.totalViews = totalViews;
    }

    public Long getTotalReach() {
        return totalReach;
    }

    public void setTotalReach(Long totalReach) {
        this.totalReach = totalReach;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}
