package com.minidoodle.domain.repository;

import com.minidoodle.domain.model.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, UUID> {

    List<Meeting> findByOrganizerUserId(UUID userId);

    @Query("SELECT m FROM Meeting m WHERE m.organizerUser.id = :userId AND m.startTime < :endTime AND m.endTime > :startTime")
    List<Meeting> findOverlappingMeetings(
        @Param("userId") UUID userId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );

    @Query("SELECT m FROM Meeting m JOIN m.participants p WHERE p.id = :userId")
    List<Meeting> findByParticipantId(@Param("userId") UUID userId);
}

