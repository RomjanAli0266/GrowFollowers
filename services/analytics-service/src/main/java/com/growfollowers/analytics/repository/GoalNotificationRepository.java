
package com.growfollowers.analytics.repository;

import com.growfollowers.analytics.entity.GoalNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GoalNotificationRepository
        extends JpaRepository<GoalNotification, Long> {

    List<GoalNotification> findAllByUserIdOrderByCreatedAtDesc(
            Long userId
    );

    Optional<GoalNotification> findByIdAndUserId(
            Long id,
            Long userId
    );

    boolean existsByGoalId(Long goalId);

    @Modifying
    @Query("""
            UPDATE GoalNotification n
            SET n.read = true
            WHERE n.userId = :userId
            AND n.read = false
            """)
    int markAllAsReadByUserId(@Param("userId") Long userId);
}
