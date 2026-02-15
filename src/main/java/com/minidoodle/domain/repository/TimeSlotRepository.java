package com.minidoodle.domain.repository;

import com.minidoodle.domain.model.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, UUID> {

    List<TimeSlot> findByUserId(UUID userId);

    @Query("SELECT ts FROM TimeSlot ts WHERE ts.user.id = :userId AND ts.startTime < :endTime AND ts.endTime > :startTime")
    List<TimeSlot> findOverlappingSlots(
        @Param("userId") UUID userId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );
}

