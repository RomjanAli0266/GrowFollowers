
package com.growfollowers.analytics.service;

import com.growfollowers.analytics.dto.GoalNotificationResponse;
import com.growfollowers.analytics.entity.GrowthGoal;
import com.growfollowers.analytics.entity.GoalNotification;
import com.growfollowers.analytics.entity.NotificationPreference;
import com.growfollowers.analytics.entity.FollowerMilestoneNotification;
import com.growfollowers.analytics.repository.GoalNotificationRepository;
import com.growfollowers.analytics.repository.GrowthGoalRepository;
import com.growfollowers.analytics.repository.NotificationPreferenceRepository;
import com.growfollowers.analytics.repository.FollowerMilestoneNotificationRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Stream;

@Service
public class GoalNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(GoalNotificationService.class);

    private static final List<Long> FOLLOWER_MILESTONES =
            List.of(100L, 500L, 1_000L, 5_000L, 10_000L,
                    50_000L, 100_000L);

    private final GrowthGoalRepository growthGoalRepository;
    private final GoalNotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final FollowerMilestoneNotificationRepository milestoneRepository;

    public GoalNotificationService(
            GrowthGoalRepository growthGoalRepository,
            GoalNotificationRepository notificationRepository,
            NotificationPreferenceRepository preferenceRepository,
            FollowerMilestoneNotificationRepository milestoneRepository
    ) {
        this.growthGoalRepository = growthGoalRepository;
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.milestoneRepository = milestoneRepository;
    }

    @Transactional
    public void checkCompletedGoals(
            Long userId,
            Long socialAccountId,
            Long currentFollowers
    ) {
        if (userId == null || socialAccountId == null
                || currentFollowers == null) {
            return;
        }

        NotificationPreference preference =
                preferenceRepository.findByUserId(userId).orElse(null);

        if (preference != null
                && (!preference.isNotificationsEnabled()
                || !preference.isGoalCompletionEnabled())) {
            return;
        }

        List<GrowthGoal> goals =
                growthGoalRepository
                        .findAllByUserIdAndSocialAccountIdOrderByCreatedAtDesc(
                                userId, socialAccountId
                        );

        for (GrowthGoal goal : goals) {
            if (currentFollowers < goal.getTargetFollowers()
                    || notificationRepository.existsByGoalId(goal.getId())) {
                continue;
            }

            GoalNotification notification = new GoalNotification(
                    userId,
                    goal.getId(),
                    "Growth Goal Completed!",
                    "Congratulations! Your goal \""
                            + goal.getTitle()
                            + "\" has reached "
                            + goal.getTargetFollowers()
                            + " followers."
            );

            notificationRepository.save(notification);

            logger.info(
                    "Completion notification created for userId={}, goalId={}",
                    userId, goal.getId()
            );
        }
    }

    @Transactional
    public void checkFollowerMilestones(
            Long userId,
            Long socialAccountId,
            Long currentFollowers
    ) {
        if (userId == null || socialAccountId == null
                || currentFollowers == null || currentFollowers < 0) {
            return;
        }

        NotificationPreference preference =
                preferenceRepository.findByUserId(userId).orElse(null);

        // Milestones use the master notification preference.
        if (preference != null && !preference.isNotificationsEnabled()) {
            return;
        }

        for (Long milestone : FOLLOWER_MILESTONES) {
            if (currentFollowers < milestone
                    || milestoneRepository
                    .existsBySocialAccountIdAndMilestone(
                            socialAccountId, milestone
                    )) {
                continue;
            }

            FollowerMilestoneNotification notification =
                    new FollowerMilestoneNotification(
                            userId,
                            socialAccountId,
                            milestone,
                            "Follower Milestone Reached!",
                            "Congratulations! Your social account has reached "
                                    + String.format("%,d", milestone)
                                    + " followers."
                    );

            milestoneRepository.save(notification);

            logger.info(
                    "Follower milestone notification created: userId={}, accountId={}, milestone={}",
                    userId, socialAccountId, milestone
            );
        }
    }

    @Transactional(readOnly = true)
    public List<GoalNotificationResponse> getUserNotifications(Long userId) {
        validateUser(userId);

        Stream<GoalNotificationResponse> goalNotifications =
                notificationRepository
                        .findAllByUserIdOrderByCreatedAtDesc(userId)
                        .stream()
                        .map(GoalNotificationResponse::new);

        List<FollowerMilestoneNotification> milestoneList =
                milestoneRepository
                        .findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId);

        Stream<GoalNotificationResponse> milestoneNotifications =
                milestoneList.stream()
                        .map(GoalNotificationResponse::new);

        return Stream.concat(goalNotifications, milestoneNotifications)
                .sorted((a, b) ->
                        b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public GoalNotificationResponse markAsRead(
            Long userId,
            Long notificationId
    ) {
        validateUser(userId);

        if (notificationId < 0) {
            FollowerMilestoneNotification notification =
                    milestoneRepository.findByIdAndUserId(
                            Math.abs(notificationId), userId
                    ).orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Notification not found"
                    ));

            notification.setRead(true);
            return new GoalNotificationResponse(
                    milestoneRepository.save(notification)
            );
        }

        GoalNotification notification =
                notificationRepository.findByIdAndUserId(
                        notificationId, userId
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found"
                ));

        notification.setRead(true);
        return new GoalNotificationResponse(
                notificationRepository.save(notification)
        );
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        validateUser(userId);

        int goalCount =
                notificationRepository.markAllAsReadByUserId(userId);

        List<FollowerMilestoneNotification> milestones =
                milestoneRepository.findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId);

        int milestoneCount = 0;

        for (FollowerMilestoneNotification notification : milestones) {
            if (!notification.isRead()) {
                notification.setRead(true);
                milestoneCount++;
            }
        }

        milestoneRepository.saveAll(milestones);

        return goalCount + milestoneCount;
    }

    @Transactional
    public void deleteNotification(Long userId, Long notificationId) {
        validateUser(userId);

        if (notificationId < 0) {
            FollowerMilestoneNotification notification =
                    milestoneRepository.findByIdAndUserId(
                            Math.abs(notificationId), userId
                    ).orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Notification not found"
                    ));

            notification.setDeleted(true);
            milestoneRepository.save(notification);
            return;
        }

        GoalNotification notification =
                notificationRepository.findByIdAndUserId(
                        notificationId, userId
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found"
                ));

        notificationRepository.delete(notification);
    }

    private void validateUser(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not authenticated"
            );
        }
    }
}
