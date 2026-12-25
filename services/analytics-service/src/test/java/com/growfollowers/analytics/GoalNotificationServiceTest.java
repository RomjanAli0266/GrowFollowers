package com.growfollowers.analytics;

import com.growfollowers.analytics.entity.FollowerMilestoneNotification;
import com.growfollowers.analytics.entity.NotificationPreference;
import com.growfollowers.analytics.repository.FollowerMilestoneNotificationRepository;
import com.growfollowers.analytics.repository.GoalNotificationRepository;
import com.growfollowers.analytics.repository.GrowthGoalRepository;
import com.growfollowers.analytics.repository.NotificationPreferenceRepository;
import com.growfollowers.analytics.service.GoalNotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.lang.reflect.Field;

import com.growfollowers.analytics.dto.GoalNotificationResponse;
import java.util.List;

class GoalNotificationServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long ACCOUNT_ID = 5L;

    private GrowthGoalRepository growthGoalRepository;
    private GoalNotificationRepository notificationRepository;
    private NotificationPreferenceRepository preferenceRepository;
    private FollowerMilestoneNotificationRepository milestoneRepository;

    private GoalNotificationService service;

    @BeforeEach
    void setUp() {
        growthGoalRepository = mock(GrowthGoalRepository.class);
        notificationRepository = mock(GoalNotificationRepository.class);
        preferenceRepository = mock(NotificationPreferenceRepository.class);
        milestoneRepository = mock(FollowerMilestoneNotificationRepository.class);

        service = new GoalNotificationService(
                growthGoalRepository,
                notificationRepository,
                preferenceRepository,
                milestoneRepository
        );

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        when(milestoneRepository.save(any(FollowerMilestoneNotification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsNotificationWhenFollowerMilestoneIsReached() {
        when(milestoneRepository.existsBySocialAccountIdAndMilestone(
                ACCOUNT_ID, 100L
        )).thenReturn(false);

        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, 100L);

        verify(milestoneRepository).save(argThat(notification ->
                notification.getMilestone().equals(100L)
                        && notification.getUserId().equals(USER_ID)
                        && notification.getSocialAccountId().equals(ACCOUNT_ID)
        ));
    }

    @Test
    void doesNotCreateDuplicateMilestoneNotification() {
        when(milestoneRepository.existsBySocialAccountIdAndMilestone(
                ACCOUNT_ID, 100L
        )).thenReturn(true);

        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, 100L);

        verify(milestoneRepository, never())
                .save(any(FollowerMilestoneNotification.class));
    }

    @Test
    void doesNotCreateNotificationWhenMasterPreferenceIsDisabled() {
        NotificationPreference preference = mock(NotificationPreference.class);

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(preference));

        when(preference.isNotificationsEnabled()).thenReturn(false);

        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, 100L);

        verify(milestoneRepository, never())
                .save(any(FollowerMilestoneNotification.class));
    }

    @Test
    void doesNotCreateNotificationForInvalidInput() {
        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, -1L);
        service.checkFollowerMilestones(null, ACCOUNT_ID, 100L);
        service.checkFollowerMilestones(USER_ID, null, 100L);
        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, null);

        verifyNoInteractions(milestoneRepository);
    }

    @Test
    void createsAllReachedMilestoneNotificationsWhenFollowerCountJumps() {
        when(milestoneRepository.existsBySocialAccountIdAndMilestone(
                eq(ACCOUNT_ID), anyLong()
        )).thenReturn(false);

        service.checkFollowerMilestones(USER_ID, ACCOUNT_ID, 1_000L);

        verify(milestoneRepository, times(3))
                .save(any(FollowerMilestoneNotification.class));

        verify(milestoneRepository).save(argThat(notification ->
                notification.getMilestone().equals(100L)
        ));

        verify(milestoneRepository).save(argThat(notification ->
                notification.getMilestone().equals(500L)
        ));

        verify(milestoneRepository).save(argThat(notification ->
                notification.getMilestone().equals(1_000L)
        ));
    }


    @Test
    void softDeletesMilestoneNotification() throws Exception {
        FollowerMilestoneNotification notification =
                new FollowerMilestoneNotification(
                        USER_ID,
                        ACCOUNT_ID,
                        100L,
                        "Follower Milestone Reached!",
                        "Reached 100 followers."
                );

        Field idField =
                FollowerMilestoneNotification.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(notification, 10L);

        when(milestoneRepository.findByIdAndUserId(10L, USER_ID))
                .thenReturn(Optional.of(notification));

        service.deleteNotification(USER_ID, -10L);

        assertTrue(notification.isDeleted());

        verify(milestoneRepository).save(notification);
    }

    @Test
    void excludesDeletedMilestoneNotificationsFromUserNotifications() {
        when(notificationRepository.findAllByUserIdOrderByCreatedAtDesc(USER_ID))
                .thenReturn(List.of());

        when(milestoneRepository
                .findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(USER_ID))
                .thenReturn(List.of());

        List<GoalNotificationResponse> result =
                service.getUserNotifications(USER_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(milestoneRepository)
                .findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(USER_ID);
    }
}