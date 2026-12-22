package com.growfollowers.socialmedia.oauth.repository;

import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InstagramBusinessIntegrationRepository
        extends JpaRepository<InstagramBusinessIntegration, Long> {

    Optional<InstagramBusinessIntegration> findByUserIdAndBusinessId(
            Long userId,
            String businessId
    );

    List<InstagramBusinessIntegration> findByUserId(Long userId);

    boolean existsByUserIdAndBusinessId(
            Long userId,
            String businessId
    );
}