
package com.growfollowers.analytics.repository;

import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AnalyticsSnapshotRepository
        extends JpaRepository<AnalyticsSnapshot, Long> {

    List<AnalyticsSnapshot> findByUserId(Long userId);

    List<AnalyticsSnapshot> findBySocialAccountId(Long socialAccountId);

    List<AnalyticsSnapshot> findByUserIdAndPlatform(
            Long userId,
            String platform
    );

    List<AnalyticsSnapshot> findByUserIdOrderByRecordedAtDesc(
            Long userId
    );

    List<AnalyticsSnapshot> findByUserIdAndSocialAccountIdOrderByRecordedAtAsc(
            Long userId,
            Long socialAccountId
    );

    List<AnalyticsSnapshot> findBySocialAccountIdOrderByRecordedAtDesc(
            Long socialAccountId
    );

    // Find snapshots belonging to a specific user's social account
    List<AnalyticsSnapshot> findByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
            Long userId,
            Long socialAccountId
    );

    List<AnalyticsSnapshot> findByUserIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    List<AnalyticsSnapshot> findByUserIdAndSocialAccountIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    // Paginated trends without date filters
    Page<AnalyticsSnapshot> findByUserIdAndSocialAccountIdOrderByRecordedAtAsc(
            Long userId,
            Long socialAccountId,
            Pageable pageable
    );

    // Paginated trends with date filters
    Page<AnalyticsSnapshot> findByUserIdAndSocialAccountIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    );

    List<AnalyticsSnapshot> findByUserIdAndRecordedAtBetweenOrderByRecordedAtDesc(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    Optional<AnalyticsSnapshot> findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
            Long userId,
            Long socialAccountId
    );

    @Modifying
    @Transactional
    @Query("DELETE FROM AnalyticsSnapshot a WHERE a.recordedAt < :cutoffDate")
    int deleteSnapshotsOlderThan(
            @Param("cutoffDate") LocalDateTime cutoffDate
    );

    Optional<AnalyticsSnapshot> findFirstByUserIdAndSocialAccountIdAndSourceOrderByRecordedAtDesc(
            Long userId,
            Long socialAccountId,
            String source
    );
}
