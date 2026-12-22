
package com.growfollowers.user.repository;

import com.growfollowers.user.entity.AdminRoleLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AdminRoleLockRepository
        extends JpaRepository<AdminRoleLock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT lockRecord FROM AdminRoleLock lockRecord WHERE lockRecord.id = :id")
    Optional<AdminRoleLock> findByIdForUpdate(@Param("id") Long id);
}
