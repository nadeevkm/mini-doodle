package com.minidoodle.api.controller;

import com.minidoodle.api.MeetingApi;
import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.api.dto.MeetingResponse;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.service.MeetingService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeetingController implements MeetingApi {

    private final MeetingService meetingService;

    public MeetingController(MeetingService meetingService) {
        this.meetingService = meetingService;
    }

    @Override
    public ResponseEntity<MeetingResponse> createMeeting(MeetingRequest request) {
        Meeting meeting = meetingService.bookMeeting(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(meeting));
    }

    @Override
    public ResponseEntity<MeetingResponse> getMeeting(UUID meetingId) {
        Meeting meeting = meetingService.getMeeting(meetingId);
        return ResponseEntity.ok(toResponse(meeting));
    }

    @Override
    public ResponseEntity<Void> deleteMeeting(UUID meetingId, UUID userId) {
        meetingService.cancelMeeting(userId, meetingId);
        return ResponseEntity.noContent().build();
    }

    private MeetingResponse toResponse(Meeting meeting) {
        List<UUID> participants = meeting.getParticipants() == null
                ? List.of()
                : meeting.getParticipants().stream().map(user -> user.getId()).toList();
        return new MeetingResponse(
                meeting.getId(),
                meeting.getOrganizerUser().getId(),
                meeting.getOrganizerSlotId(),
                meeting.getTitle(),
                meeting.getDescription(),
                participants,
                meeting.getStartTime(),
                meeting.getEndTime()
        );
    }
}
