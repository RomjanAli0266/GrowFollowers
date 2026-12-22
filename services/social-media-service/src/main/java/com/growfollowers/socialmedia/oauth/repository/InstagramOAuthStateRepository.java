
package com.growfollowers.socialmedia.oauth.repository;

import com.growfollowers.socialmedia.oauth.entity.InstagramOAuthState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface InstagramOAuthStateRepository
        extends JpaRepository<InstagramOAuthState, Long> {

    Optional<InstagramOAuthState> findByStateHash(String stateHash);

    @Modifying
    @Query("""
            UPDATE InstagramOAuthState s
            SET s.consumedAt = :now
            WHERE s.stateHash = :stateHash
              AND s.expiresAt > :now
              AND s.consumedAt IS NULL
            """)
    int consumeState(
            @Param("stateHash") String stateHash,
            @Param("now") Instant now
    );
}
