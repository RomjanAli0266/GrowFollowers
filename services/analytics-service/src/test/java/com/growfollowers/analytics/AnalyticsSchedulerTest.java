
package com.growfollowers.analytics;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.dto.SocialMetrics;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.provider.SocialMetricsProvider;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;
import com.growfollowers.analytics.scheduler.AnalyticsScheduler;
import com.growfollowers.analytics.service.ScheduledAnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.growfollowers.analytics.service.GoalNotificationService;

@ExtendWith(MockitoExtension.class)
class AnalyticsSchedulerTest {

    private static final Long USER_ID = 1L;
    private static final Long ACCOUNT_ID = 5L;

    @Mock
    private ScheduledAnalyticsService scheduledAnalyticsService;

    @Mock
    private SocialMetricsProvider socialMetricsProvider;

    @Mock
    private AnalyticsSnapshotRepository repository;

    @Mock
    private GoalNotificationService goalNotificationService;

    private AnalyticsScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new AnalyticsScheduler(
                scheduledAnalyticsService,
                socialMetricsProvider,
                repository,
                goalNotificationService
        );

        ReflectionTestUtils.setField(
                scheduler, "snapshotIntervalMinutes", 1440L
        );
    }

    @Test
    void savesSnapshotWhenRealMetricsAreAvailable() {
        SocialAccountResponse account = account(ACCOUNT_ID);
        SocialMetrics metrics = metrics(
                414L, 529L, 41L, 100L, 20L, 10L, 50L
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics);
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.empty());

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);
        verify(repository).save(captor.capture());

        AnalyticsSnapshot saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals(ACCOUNT_ID, saved.getSocialAccountId());
        assertEquals("INSTAGRAM", saved.getPlatform());
        assertEquals(414L, saved.getFollowers());
        assertEquals("LIVE_API", saved.getSource());
    }

    @Test
    void doesNotSaveSnapshotWhenMetricsAreNull() {
        SocialAccountResponse account = account(ACCOUNT_ID);

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(null);

        scheduler.collectAnalytics();

        verify(repository, never()).save(any());
    }

    @Test
    void skipsSnapshotWhenLiveMetricsAreUnchangedAndRecent() {
        SocialAccountResponse account = account(ACCOUNT_ID);
        AnalyticsSnapshot previous = previousSnapshot(414L, "LIVE_API");
        setRecordedAt(previous, LocalDateTime.now().minusMinutes(30));

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics(
                414L, 529L, 41L, 100L, 20L, 10L, 50L
        ));
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        verify(repository, never()).save(any());
    }

    @Test
    void ignoresUnavailableMetricsWhenComparingRecentLiveSnapshot() {
        SocialAccountResponse account = account(ACCOUNT_ID);

        AnalyticsSnapshot previous = previousSnapshot(414L, "LIVE_API");
        setRecordedAt(previous, LocalDateTime.now().minusMinutes(30));

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));

        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics(
                414L, 529L, 41L, null, null, null, null
        ));

        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        verify(repository, never()).save(any());
    }

    @Test
    void preservesPreviousLiveMetricsWhenCurrentMetricsAreUnavailable() {
        SocialAccountResponse account = account(ACCOUNT_ID);

        AnalyticsSnapshot previous = previousSnapshot(414L, "LIVE_API");
        setRecordedAt(previous, LocalDateTime.now().minusDays(2));

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));

        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics(
                415L, 529L, 42L, null, null, null, null
        ));

        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);

        verify(repository).save(captor.capture());

        AnalyticsSnapshot saved = captor.getValue();

        assertEquals(415L, saved.getFollowers());
        assertEquals(529L, saved.getFollowing());
        assertEquals(42L, saved.getTotalPosts());

        assertEquals(100L, saved.getTotalLikes());
        assertEquals(20L, saved.getTotalComments());
        assertEquals(10L, saved.getTotalShares());
        assertEquals(50L, saved.getTotalViews());

        assertEquals("LIVE_API", saved.getSource());
    }

    @Test
    void savesSnapshotWhenMetricsHaveChanged() {
        SocialAccountResponse account = account(ACCOUNT_ID);
        AnalyticsSnapshot previous = previousSnapshot(414L, "LIVE_API");
        setRecordedAt(previous, LocalDateTime.now().minusMinutes(30));

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics(
                415L, 529L, 41L, 100L, 20L, 10L, 50L
        ));
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);
        verify(repository).save(captor.capture());

        assertEquals(415L, captor.getValue().getFollowers());
        assertEquals("LIVE_API", captor.getValue().getSource());
    }

    @Test
    void continuesProcessingOtherAccountsWhenOneAccountFails() {
        Long secondAccountId = 6L;
        SocialAccountResponse first = account(ACCOUNT_ID);
        SocialAccountResponse second = account(secondAccountId);
        SocialMetrics secondMetrics = metrics(
                500L, 300L, 20L, 100L, 50L, 10L, 80L
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(first, second));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenThrow(new RuntimeException("API unavailable"));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, secondAccountId, "INSTAGRAM"
        )).thenReturn(secondMetrics);
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, secondAccountId
        )).thenReturn(Optional.empty());

        scheduler.collectAnalytics();

        verify(repository).save(argThat(snapshot ->
                secondAccountId.equals(snapshot.getSocialAccountId())
        ));
    }

    @Test
    void savesLiveSnapshotWhenPreviousSnapshotIsNotVerified() {
        SocialAccountResponse account = account(ACCOUNT_ID);
        AnalyticsSnapshot previous = previousSnapshot(414L, "MANUAL");
        SocialMetrics metrics = metrics(
                414L, 529L, 41L, 100L, 20L, 10L, 50L
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics);
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);
        verify(repository).save(captor.capture());

        assertEquals("LIVE_API", captor.getValue().getSource());
    }

    @Test
    void savesSnapshotWhenOnlyPartialMetricsAreAvailable() {
        SocialAccountResponse account = account(ACCOUNT_ID);
        SocialMetrics metrics = metrics(
                414L, 529L, 41L, null, null, null, null
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));
        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics);
        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.empty());

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);
        verify(repository).save(captor.capture());

        assertEquals(414L, captor.getValue().getFollowers());
        assertNull(captor.getValue().getTotalLikes());
        assertEquals("LIVE_API", captor.getValue().getSource());
    }


    @Test
    void savesSnapshotWhenOnlyEngagementMetricIsAvailable() {
        SocialAccountResponse account = account(ACCOUNT_ID);

        SocialMetrics metrics = new SocialMetrics(
                null, null, null, null, null, null, 25L, null
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));

        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics);

        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.empty());

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);

        verify(repository).save(captor.capture());

        assertEquals(25L, captor.getValue().getTotalEngagements());
        assertEquals("LIVE_API", captor.getValue().getSource());
    }

    @Test
    void savesSnapshotWhenOnlyEngagementMetricHasChanged() {
        SocialAccountResponse account = account(ACCOUNT_ID);

        AnalyticsSnapshot previous = new AnalyticsSnapshot(
                USER_ID, ACCOUNT_ID, "INSTAGRAM",
                414L, 529L, 41L, 100L, 20L, 10L, 10L, 50L
        );

        previous.setSource("LIVE_API");
        setRecordedAt(previous, LocalDateTime.now().minusMinutes(30));

        SocialMetrics metrics = new SocialMetrics(
                414L, 529L, 41L, 100L, 20L, 10L, 11L, 50L
        );

        when(scheduledAnalyticsService.getConnectedAccounts())
                .thenReturn(List.of(account));

        when(socialMetricsProvider.fetchMetrics(
                USER_ID, ACCOUNT_ID, "INSTAGRAM"
        )).thenReturn(metrics);

        when(repository.findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                USER_ID, ACCOUNT_ID
        )).thenReturn(Optional.of(previous));

        scheduler.collectAnalytics();

        ArgumentCaptor<AnalyticsSnapshot> captor =
                ArgumentCaptor.forClass(AnalyticsSnapshot.class);

        verify(repository).save(captor.capture());

        assertEquals(11L, captor.getValue().getTotalEngagements());
        assertEquals(414L, captor.getValue().getFollowers());
        assertEquals("LIVE_API", captor.getValue().getSource());
    }


    private SocialAccountResponse account(Long accountId) {
        SocialAccountResponse account = mock(SocialAccountResponse.class);
        when(account.getId()).thenReturn(accountId);
        when(account.getUserId()).thenReturn(USER_ID);
        when(account.getPlatform()).thenReturn("INSTAGRAM");
        return account;
    }

    private SocialMetrics metrics(
            Long followers, Long following, Long posts,
            Long likes, Long comments, Long shares, Long views
    ) {
        return new SocialMetrics(
                followers, following, posts, likes, comments, shares, views
        );
    }

    private AnalyticsSnapshot previousSnapshot(Long followers, String source) {
        AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
                USER_ID, ACCOUNT_ID, "INSTAGRAM",
                followers, 529L, 41L, 100L, 20L, 10L, 50L
        );
        snapshot.setSource(source);
        return snapshot;
    }

    private void setRecordedAt(
            AnalyticsSnapshot snapshot, LocalDateTime recordedAt
    ) {
        try {
            Field field = AnalyticsSnapshot.class.getDeclaredField("recordedAt");
            field.setAccessible(true);
            field.set(snapshot, recordedAt);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Unable to set snapshot timestamp", exception
            );
        }
    }
}
