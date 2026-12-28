
package com.growfollowers.analytics;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;
import com.growfollowers.analytics.client.SocialAccountClient;
import com.growfollowers.analytics.service.AnalyticsSnapshotService;
import com.growfollowers.analytics.service.ScheduledAnalyticsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceApplicationTests {

	private static final Long USER_ID = 1L;
	private static final Long CONNECTED_ACCOUNT_ID = 5L;
	private static final Long DISCONNECTED_ACCOUNT_ID = 2L;

	@Mock
	private AnalyticsSnapshotRepository repository;

	@Mock
	private SocialAccountClient socialAccountClient;

	@Mock
	private ScheduledAnalyticsService scheduledAnalyticsService;

	private AnalyticsSnapshotService service;

	@BeforeEach
	void setUp() {
		service = new AnalyticsSnapshotService(
				repository,
				socialAccountClient,
				scheduledAnalyticsService
		);
	}

	@Test
	void getUserAnalyticsReturnsOnlyConnectedAccountSnapshots() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		AnalyticsSnapshot connectedSnapshot =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 414L,
						LocalDateTime.of(2026, 12, 17, 10, 0));

		AnalyticsSnapshot disconnectedSnapshot =
				snapshot(USER_ID, DISCONNECTED_ACCOUNT_ID, 2500L,
						LocalDateTime.of(2026, 12, 17, 9, 0));

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(
						connectedSnapshot,
						disconnectedSnapshot
				));

		List<AnalyticsSnapshot> result =
				service.getUserAnalytics(USER_ID);

		assertEquals(1, result.size());
		assertEquals(
				CONNECTED_ACCOUNT_ID,
				result.get(0).getSocialAccountId()
		);
		assertEquals(414L, result.get(0).getFollowers());
	}

	@Test
	void getUserAnalyticsExcludesAccountsBelongingToAnotherUser() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		AnalyticsSnapshot ownSnapshot =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 414L,
						LocalDateTime.of(2026, 12, 17, 10, 0));

		AnalyticsSnapshot otherAccountSnapshot =
				snapshot(2L, 9L, 900L,
						LocalDateTime.of(2026, 12, 17, 9, 0));

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(
						ownSnapshot,
						otherAccountSnapshot
				));

		List<AnalyticsSnapshot> result =
				service.getUserAnalytics(USER_ID);

		assertEquals(1, result.size());
		assertEquals(USER_ID, result.get(0).getUserId());
	}

	@Test
	void getAccountAnalyticsRejectsDisconnectedAccount() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> service.getAccountAnalytics(
						USER_ID,
						DISCONNECTED_ACCOUNT_ID
				)
		);

		assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
		verify(repository, never())
				.findByUserIdOrderByRecordedAtDesc(anyLong());
	}

	@Test
	void getAccountAnalyticsReturnsOnlyRequestedConnectedAccount() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		AnalyticsSnapshot requested =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 414L,
						LocalDateTime.of(2026, 12, 17, 10, 0));

		AnalyticsSnapshot another =
				snapshot(USER_ID, 8L, 1000L,
						LocalDateTime.of(2026, 12, 17, 9, 0));

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(requested, another));

		List<AnalyticsSnapshot> result =
				service.getAccountAnalytics(
						USER_ID,
						CONNECTED_ACCOUNT_ID
				);

		assertEquals(1, result.size());
		assertEquals(
				CONNECTED_ACCOUNT_ID,
				result.get(0).getSocialAccountId()
		);
	}

	@Test
	void followerGrowthUsesChronologicalSnapshots() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		AnalyticsSnapshot older =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 400L,
						LocalDateTime.of(2026, 12, 16, 10, 0));

		AnalyticsSnapshot newer =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 414L,
						LocalDateTime.of(2026, 12, 17, 10, 0));

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(newer, older));

		var result = service.getFollowerGrowth(
				USER_ID,
				CONNECTED_ACCOUNT_ID
		);

		assertNotNull(result);
		assertEquals(14L, result.getFollowerIncrease());
		assertEquals(3.5, result.getGrowthPercentage());
	}

	@Test
	void dateRangeIncludesStartAndEndBoundaries() {
		mockConnectedAccount(CONNECTED_ACCOUNT_ID, USER_ID);

		LocalDateTime start =
				LocalDateTime.of(2026, 12, 16, 10, 0);

		LocalDateTime end =
				LocalDateTime.of(2026, 12, 17, 10, 0);

		AnalyticsSnapshot atStart =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 400L, start);

		AnalyticsSnapshot atEnd =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 414L, end);

		AnalyticsSnapshot outsideRange =
				snapshot(USER_ID, CONNECTED_ACCOUNT_ID, 390L,
						start.minusSeconds(1));

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(
						atEnd,
						atStart,
						outsideRange
				));

		List<AnalyticsSnapshot> result =
				service.getAnalyticsByDateRange(
						USER_ID,
						start,
						end
				);

		assertEquals(2, result.size());
		assertEquals(400L, result.get(0).getFollowers());
		assertEquals(414L, result.get(1).getFollowers());
	}

	@Test
	void invalidDateRangeReturnsBadRequest() {
		LocalDateTime start =
				LocalDateTime.of(2026, 12, 18, 10, 0);

		LocalDateTime end =
				LocalDateTime.of(2026, 12, 17, 10, 0);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> service.getAnalyticsByDateRange(
						USER_ID,
						start,
						end
				)
		);

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
	}


	@Test
	void dashboardPreservesZeroWhenAnotherPlatformMetricIsUnavailable() {
		Long facebookAccountId = 8L;
		Long instagramAccountId = 5L;

		mockConnectedAccounts(
				facebookAccountId,
				instagramAccountId
		);

		AnalyticsSnapshot facebook = dashboardSnapshot(
				facebookAccountId, "FACEBOOK", 1L, 0L, 0L
		);

		AnalyticsSnapshot instagram = dashboardSnapshot(
				instagramAccountId, "INSTAGRAM", 417L, null, null
		);

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(facebook, instagram));

		var result = service.getAnalyticsDashboard(USER_ID);

		assertEquals(2L, result.getTotalPlatformsTracked());
		assertEquals(0L, result.getTotalEngagements());
		assertEquals(0L, result.getTotalViews());

		assertEquals(0L,
				result.getAccountPerformances().get(0).getTotalEngagements());

		assertNull(
				result.getAccountPerformances().get(1).getTotalEngagements()
		);

		assertEquals(0L,
				result.getPlatformPerformances().get(0).getTotalEngagements());

		assertNull(
				result.getPlatformPerformances().get(1).getTotalEngagements()
		);
	}

	@Test
	void dashboardReturnsNullWhenMetricIsUnavailableOnAllPlatforms() {
		mockConnectedAccounts(8L, 5L);

		AnalyticsSnapshot facebook = dashboardSnapshot(
				8L, "FACEBOOK", 1L, null, null
		);

		AnalyticsSnapshot instagram = dashboardSnapshot(
				5L, "INSTAGRAM", 417L, null, null
		);

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(facebook, instagram));

		var result = service.getAnalyticsDashboard(USER_ID);

		assertNull(result.getTotalEngagements());
		assertNull(result.getTotalViews());
	}

	@Test
	void dashboardSumsAvailableEngagementMetricsAcrossPlatforms() {
		mockConnectedAccounts(8L, 5L);

		AnalyticsSnapshot facebook = dashboardSnapshot(
				8L, "FACEBOOK", 1L, 10L, 5L
		);

		AnalyticsSnapshot instagram = dashboardSnapshot(
				5L, "INSTAGRAM", 417L, 20L, 15L
		);

		when(repository.findByUserIdOrderByRecordedAtDesc(USER_ID))
				.thenReturn(List.of(facebook, instagram));

		var result = service.getAnalyticsDashboard(USER_ID);

		assertEquals(30L, result.getTotalEngagements());
		assertEquals(20L, result.getTotalViews());
	}


	private void mockConnectedAccount(Long accountId, Long userId) {
		SocialAccountResponse account =
				mock(SocialAccountResponse.class);

		when(account.getId()).thenReturn(accountId);
		when(account.getUserId()).thenReturn(userId);

		when(scheduledAnalyticsService.getConnectedAccounts())
				.thenReturn(List.of(account));
	}


	private void mockConnectedAccounts(Long... accountIds) {
		List<SocialAccountResponse> accounts =
				java.util.Arrays.stream(accountIds)
						.map(accountId -> {
							SocialAccountResponse account =
									mock(SocialAccountResponse.class);

							when(account.getId()).thenReturn(accountId);
							when(account.getUserId()).thenReturn(USER_ID);

							return account;
						})
						.toList();

		when(scheduledAnalyticsService.getConnectedAccounts())
				.thenReturn(accounts);
	}

	private AnalyticsSnapshot dashboardSnapshot(
			Long accountId,
			String platform,
			Long followers,
			Long engagements,
			Long views) {

		AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
				USER_ID,
				accountId,
				platform,
				followers,
				null,
				null,
				null,
				null,
				null,
				engagements,
				views
		);

		snapshot.setSource("LIVE_API");
		return snapshot;
	}


	private AnalyticsSnapshot snapshot(
			Long userId,
			Long accountId,
			Long followers,
			LocalDateTime recordedAt) {

		AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
				userId,
				accountId,
				"INSTAGRAM",
				followers,
				529L,
				41L,
				null,
				null,
				null,
				null
		);

		// Test fixtures represent verified live API snapshots.
		snapshot.setSource("LIVE_API");

		setRecordedAt(snapshot, recordedAt);
		return snapshot;
	}

	private void setRecordedAt(
			AnalyticsSnapshot snapshot,
			LocalDateTime recordedAt) {

		try {
			Field field =
					AnalyticsSnapshot.class.getDeclaredField("recordedAt");

			field.setAccessible(true);
			field.set(snapshot, recordedAt);

		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(
					"Unable to set snapshot timestamp for test",
					exception
			);
		}
	}
}
