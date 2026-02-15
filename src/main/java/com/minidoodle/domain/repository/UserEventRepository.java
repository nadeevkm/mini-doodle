package com.minidoodle.domain.repository;

import com.minidoodle.domain.model.UserEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface UserEventRepository extends JpaRepository<UserEvent, UUID> {

    List<UserEvent> findByUserId(UUID userId);

    @Query("SELECT ue FROM UserEvent ue WHERE ue.user.id = :userId AND ue.startTime < :endTime AND ue.endTime > :startTime")
    List<UserEvent> findOverlappingEvents(
        @Param("userId") UUID userId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );

    List<UserEvent> findByMeetingId(UUID meetingId);
}

