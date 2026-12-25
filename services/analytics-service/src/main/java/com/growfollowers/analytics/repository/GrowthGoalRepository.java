package com.growfollowers.analytics.repository;

import com.growfollowers.analytics.entity.GrowthGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GrowthGoalRepository
        extends JpaRepository<GrowthGoal, Long> {

    List<GrowthGoal> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<GrowthGoal> findAllByUserIdAndSocialAccountIdOrderByCreatedAtDesc(
            Long userId,
            Long socialAccountId
    );

    Optional<GrowthGoal> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndSocialAccountId(Long userId, Long socialAccountId);
}