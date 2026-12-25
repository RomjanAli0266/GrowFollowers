
package com.growfollowers.user.repository;

import com.growfollowers.user.entity.AdminActivityLog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface AdminActivityLogRepository
        extends JpaRepository<AdminActivityLog, Long> {

    @Query("""
            SELECT log
            FROM AdminActivityLog log
            WHERE
                (:actorEmail IS NULL OR
                    LOWER(log.actorEmail) LIKE
                    LOWER(CONCAT('%', :actorEmail, '%')))
            AND
                (:targetUserEmail IS NULL OR
                    LOWER(log.targetUserEmail) LIKE
                    LOWER(CONCAT('%', :targetUserEmail, '%')))
            AND
                (:targetUserId IS NULL OR
                    log.targetUserId = :targetUserId)
            AND
                (:actionType IS NULL OR
                    log.actionType = :actionType)
            AND
                (:fromDate IS NULL OR
                    log.createdAt >= :fromDate)
            AND
                (:toDate IS NULL OR
                    log.createdAt <= :toDate)
            """)
    Page<AdminActivityLog> searchActivityLogs(
            @Param("actorEmail") String actorEmail,
            @Param("targetUserEmail") String targetUserEmail,
            @Param("targetUserId") Long targetUserId,
            @Param("actionType") String actionType,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );
}
