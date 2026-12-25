
package com.growfollowers.analytics.repository;

import com.growfollowers.analytics.entity.FollowerMilestoneNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowerMilestoneNotificationRepository
        extends JpaRepository<FollowerMilestoneNotification, Long> {

    boolean existsBySocialAccountIdAndMilestone(
            Long socialAccountId,
            Long milestone
    );

    List<FollowerMilestoneNotification>
    findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<FollowerMilestoneNotification>
    findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId);

    Optional<FollowerMilestoneNotification> findByIdAndUserId(
            Long id,
            Long userId
    );
}
