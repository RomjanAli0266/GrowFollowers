
package com.growfollowers.socialmedia.oauth.repository;

import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacebookPageIntegrationRepository
        extends JpaRepository<FacebookPageIntegration, Long> {

    Optional<FacebookPageIntegration> findByUserIdAndPageId(
            Long userId,
            String pageId
    );

    List<FacebookPageIntegration> findByUserIdAndStatus(
            Long userId,
            String status
    );
}
