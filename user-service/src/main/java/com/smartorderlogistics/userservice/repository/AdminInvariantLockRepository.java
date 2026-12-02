package com.smartorderlogistics.userservice.repository;

import com.smartorderlogistics.userservice.entity.AdminInvariantLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AdminInvariantLockRepository
        extends JpaRepository<AdminInvariantLock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT l
            FROM AdminInvariantLock l
            WHERE l.id = 1
            """)
    Optional<AdminInvariantLock> findLockRowForUpdate();
}