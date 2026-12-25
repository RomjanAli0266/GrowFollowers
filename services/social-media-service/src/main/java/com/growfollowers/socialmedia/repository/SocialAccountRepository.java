
package com.growfollowers.socialmedia.repository;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

    List<SocialAccount> findByUserId(Long userId);

    List<SocialAccount> findByUserIdAndPlatform(Long userId, Platform platform);

    List<SocialAccount> findByUserIdAndPlatformAndBusinessId(
            Long userId,
            Platform platform,
            String businessId
    );

    Optional<SocialAccount> findByIdAndUserId(Long id, Long userId);

    Optional<SocialAccount> findByUserIdAndPlatformAndUsername(
            Long userId,
            Platform platform,
            String username
    );

    boolean existsByUserIdAndPlatformAndUsername(
            Long userId,
            Platform platform,
            String username
    );

    Page<SocialAccount> findByUserId(Long userId, Pageable pageable);

    Optional<SocialAccount> findByUserIdAndPlatformAndPlatformAccountId(
            Long userId,
            Platform platform,
            String platformAccountId
    );
}
