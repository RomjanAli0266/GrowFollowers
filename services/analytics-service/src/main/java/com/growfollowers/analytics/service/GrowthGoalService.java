
package com.growfollowers.analytics.service;

import com.growfollowers.analytics.client.SocialAccountClient;
import com.growfollowers.analytics.dto.GrowthGoalRequest;
import com.growfollowers.analytics.dto.GrowthGoalResponse;
import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.entity.GrowthGoal;
import com.growfollowers.analytics.repository.GrowthGoalRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class GrowthGoalService {

    private final GrowthGoalRepository goalRepository;
    private final AnalyticsSnapshotService analyticsSnapshotService;
    private final SocialAccountClient socialAccountClient;
    private final ScheduledAnalyticsService scheduledAnalyticsService;

    public GrowthGoalService(
            GrowthGoalRepository goalRepository,
            AnalyticsSnapshotService analyticsSnapshotService,
            SocialAccountClient socialAccountClient,
            ScheduledAnalyticsService scheduledAnalyticsService
    ) {
        this.goalRepository = goalRepository;
        this.analyticsSnapshotService = analyticsSnapshotService;
        this.socialAccountClient = socialAccountClient;
        this.scheduledAnalyticsService = scheduledAnalyticsService;
    }

    public GrowthGoalResponse createGoal(
            Long userId,
            String authorizationHeader,
            GrowthGoalRequest request
    ) {
        SocialAccountResponse account = requireOwnedConnectedAccount(
                userId,
                request.getSocialAccountId(),
                authorizationHeader
        );

        GrowthGoal goal = new GrowthGoal();
        goal.setUserId(userId);
        goal.setSocialAccountId(account.getId());
        applyRequest(goal, request);

        return toResponse(goalRepository.save(goal), account);
    }

    @Transactional(readOnly = true)
    public List<GrowthGoalResponse> getUserGoals(Long userId) {

        return goalRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(goal -> {
                    SocialAccountResponse account =
                            findConnectedAccount(
                                    userId,
                                    goal.getSocialAccountId()
                            );

                    return toResponse(goal, account);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public GrowthGoalResponse getGoal(
            Long userId,
            Long goalId
    ) {
        GrowthGoal goal = findUserGoal(userId, goalId);

        SocialAccountResponse account = findConnectedAccount(
                userId,
                goal.getSocialAccountId()
        );

        return toResponse(goal, account);
    }

    public GrowthGoalResponse updateGoal(
            Long userId,
            Long goalId,
            String authorizationHeader,
            GrowthGoalRequest request
    ) {
        GrowthGoal goal = findUserGoal(userId, goalId);

        SocialAccountResponse account = requireOwnedConnectedAccount(
                userId,
                request.getSocialAccountId(),
                authorizationHeader
        );

        goal.setSocialAccountId(account.getId());
        applyRequest(goal, request);

        return toResponse(goalRepository.save(goal), account);
    }

    public void deleteGoal(Long userId, Long goalId) {

        GrowthGoal goal = findUserGoal(userId, goalId);
        goalRepository.delete(goal);
    }

    private void applyRequest(
            GrowthGoal goal,
            GrowthGoalRequest request
    ) {
        goal.setTitle(request.getTitle().trim());
        goal.setTargetFollowers(request.getTargetFollowers());
        goal.setTargetDate(request.getTargetDate());
    }

    private GrowthGoal findUserGoal(
            Long userId,
            Long goalId
    ) {
        return goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Growth goal not found"
                ));
    }

    private SocialAccountResponse requireOwnedConnectedAccount(
            Long userId,
            Long socialAccountId,
            String authorizationHeader
    ) {
        if (socialAccountId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Social account ID is required"
            );
        }

        socialAccountClient.verifyAccountOwnership(
                socialAccountId,
                authorizationHeader
        );

        return scheduledAnalyticsService.getConnectedAccounts()
                .stream()
                .filter(account -> userId.equals(account.getUserId()))
                .filter(account -> socialAccountId.equals(account.getId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Connected social media account not found"
                ));
    }

    private SocialAccountResponse findConnectedAccount(
            Long userId,
            Long socialAccountId
    ) {
        return scheduledAnalyticsService.getConnectedAccounts()
                .stream()
                .filter(account -> userId.equals(account.getUserId()))
                .filter(account -> socialAccountId.equals(account.getId()))
                .findFirst()
                .orElse(null);
    }

    private GrowthGoalResponse toResponse(
            GrowthGoal goal,
            SocialAccountResponse account
    ) {
        List<AnalyticsSnapshot> snapshots =
                analyticsSnapshotService.getAccountAnalyticsHistory(
                        goal.getUserId(),
                        goal.getSocialAccountId()
                );

        Long currentFollowers = snapshots.stream()
                .filter(snapshot -> snapshot.getFollowers() != null)
                .max(Comparator.comparing(
                        AnalyticsSnapshot::getRecordedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                ))
                .map(AnalyticsSnapshot::getFollowers)
                .orElse(null);

        Long targetFollowers = goal.getTargetFollowers();

        Long remainingFollowers = currentFollowers == null
                ? null
                : Math.max(0L, targetFollowers - currentFollowers);

        double progress = currentFollowers == null
                ? 0.0
                : Math.min(
                100.0,
                (currentFollowers * 100.0) / targetFollowers
        );

        String status;

        if (currentFollowers != null &&
                currentFollowers >= targetFollowers) {
            status = "COMPLETED";
        } else if (goal.getTargetDate().isBefore(LocalDate.now())) {
            status = "OVERDUE";
        } else {
            status = "ACTIVE";
        }

        return new GrowthGoalResponse(
                goal.getId(),
                goal.getSocialAccountId(),
                account != null ? account.getPlatform() : null,
                account != null ? account.getUsername() : null,
                goal.getTitle(),
                currentFollowers,
                targetFollowers,
                remainingFollowers,
                Math.round(progress * 100.0) / 100.0,
                goal.getTargetDate(),
                status,
                goal.getCreatedAt(),
                goal.getUpdatedAt()
        );
    }
}
