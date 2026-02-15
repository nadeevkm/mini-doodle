package com.minidoodle.api.controller;

import com.minidoodle.api.TimeSlotApi;
import com.minidoodle.api.dto.TimeSlotCreateRequest;
import com.minidoodle.api.dto.TimeSlotResponse;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.api.dto.TimeSlotUpdateRequest;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.service.TimeSlotService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TimeSlotController implements TimeSlotApi {

    private final TimeSlotService timeSlotService;

    public TimeSlotController(TimeSlotService timeSlotService) {
        this.timeSlotService = timeSlotService;
    }

    @Override
    public ResponseEntity<TimeSlotResponse> createTimeSlot(UUID userId, TimeSlotCreateRequest request) {
        TimeSlotStatus status = request.status() == null ? TimeSlotStatus.FREE : request.status();
        TimeSlot slot = timeSlotService.createSlot(
                userId,
                request.startTime(),
                request.endTime(),
                status
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(slot));
    }

    @Override
    public ResponseEntity<TimeSlotResponse> updateTimeSlot(UUID userId, UUID slotId, TimeSlotUpdateRequest request) {
        TimeSlot slot = timeSlotService.updateSlot(
                userId,
                slotId,
                java.util.Optional.ofNullable(request.startTime()),
                java.util.Optional.ofNullable(request.endTime()),
                java.util.Optional.ofNullable(request.status())
        );
        return ResponseEntity.ok(toResponse(slot));
    }

    @Override
    public ResponseEntity<Void> deleteTimeSlot(UUID userId, UUID slotId) {
        timeSlotService.deleteSlot(userId, slotId);
        return ResponseEntity.noContent().build();
    }

    private TimeSlotResponse toResponse(TimeSlot slot) {
        return new TimeSlotResponse(
                slot.getId(),
                slot.getUser().getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getStatus(),
                slot.getMeetingId()
        );
    }
}
