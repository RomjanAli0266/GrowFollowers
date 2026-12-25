
package com.growfollowers.user.repository;

import com.growfollowers.user.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // Referral code lookup
    Optional<User> findByReferralCode(String referralCode);

    boolean existsByReferralCode(String referralCode);

    // Admin dashboard statistics
    long countByRole(String role);

    long countByActiveTrue();

    long countByActiveFalse();

    long countByRoleAndActiveTrue(String role);

    // Registration counts grouped by date
    @Query("""
        SELECT CAST(u.createdAt AS date), COUNT(u)
        FROM User u
        WHERE u.createdAt >= :startDate
          AND u.createdAt < :endDate
        GROUP BY CAST(u.createdAt AS date)
        ORDER BY CAST(u.createdAt AS date)
        """)
    List<Object[]> findRegistrationCountsByDate(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Acquisition source distribution
    @Query("""
        SELECT u.acquisitionSource, COUNT(u)
        FROM User u
        GROUP BY u.acquisitionSource
        ORDER BY u.acquisitionSource
        """)
    List<Object[]> findAcquisitionSourceCounts();

    // Monthly acquisition grouped by source
    @Query("""
        SELECT YEAR(u.createdAt), MONTH(u.createdAt),
               u.acquisitionSource, COUNT(u)
        FROM User u
        GROUP BY YEAR(u.createdAt), MONTH(u.createdAt),
                 u.acquisitionSource
        ORDER BY YEAR(u.createdAt), MONTH(u.createdAt)
        """)
    List<Object[]> findMonthlyAcquisitionCounts();

    // Total successful referral registrations
    long countByReferredByIsNotNull();

    // Top referrers with their successful referral registration counts
    @Query("""
        SELECT u.id, u.fullName, u.email, u.referralCode,
               COUNT(referredUser)
        FROM User u
        JOIN User referredUser ON referredUser.referredBy = u
        GROUP BY u.id, u.fullName, u.email, u.referralCode
        ORDER BY COUNT(referredUser) DESC
        """)
    List<Object[]> findTopReferrers();

    // Daily successful referral registrations
    @Query("""
        SELECT CAST(u.createdAt AS date), COUNT(u)
        FROM User u
        WHERE u.referredBy IS NOT NULL
          AND u.createdAt >= :startDate
          AND u.createdAt < :endDate
        GROUP BY CAST(u.createdAt AS date)
        ORDER BY CAST(u.createdAt AS date)
        """)
    List<Object[]> findReferralRegistrationCountsByDate(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Lock a user record while transferring admin ownership
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") Long userId);
}
