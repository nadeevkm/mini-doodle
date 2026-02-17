package com.minidoodle.domain.repository;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, UUID> {

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.user.id = :userId AND ts.startTime < :endTime AND ts.endTime > :startTime")
    List<TimeSlot> findOverlappingSlots(
            @Param("userId") UUID userId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.user.id = :userId AND ts.status = TimeSlotStatus.BUSY AND ts.startTime < :endTime AND ts.endTime > :startTime")
    List<TimeSlot> findOverlappingBusySlots(
        @Param("userId") UUID userId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );

    @Query("SELECT COUNT(ts) > 0 FROM TimeSlot ts WHERE ts.user.id = :userId AND ts.status = TimeSlotStatus.FREE AND ts.startTime <= :startTime AND ts.endTime >= :endTime")
    boolean hasAvailableFreeInterval(
        @Param("userId") UUID userId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );

    List<TimeSlot> findByUserIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
        UUID userId,
        TimeSlotStatus status,
        Instant endTime,
        Instant startTime
    );
}
