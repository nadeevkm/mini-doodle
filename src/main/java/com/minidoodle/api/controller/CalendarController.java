package com.minidoodle.api.controller;

import com.minidoodle.api.CalendarApi;
import com.minidoodle.api.dto.CalendarResponse;
import com.minidoodle.api.dto.TimeSlotResponse;
import com.minidoodle.api.dto.TimeWindowResponse;
import com.minidoodle.api.dto.UserEventResponse;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.service.CalendarService;
import com.minidoodle.domain.service.UserCalendar;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CalendarController implements CalendarApi {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @Override
    public ResponseEntity<CalendarResponse> getUserCalendar(UUID userId, Instant from, Instant to) {
        UserCalendar snapshot = calendarService.getCalendar(userId, from, to);
        CalendarResponse response = new CalendarResponse(
                snapshot.declaredFreeSlots().stream().map(this::toTimeSlotResponse).toList(),
                snapshot.declaredBusySlots().stream().map(this::toTimeSlotResponse).toList(),
                snapshot.userEvents().stream().map(this::toUserEventResponse).toList(),
                snapshot.effectiveFreeWindows().stream().map(window -> new TimeWindowResponse(window.start(), window.end())).toList()
        );
        return ResponseEntity.ok(response);
    }

    private TimeSlotResponse toTimeSlotResponse(TimeSlot slot) {
        return new TimeSlotResponse(
                slot.getId(),
                slot.getUser().getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getStatus(),
                slot.getMeetingId()
        );
    }

    private UserEventResponse toUserEventResponse(UserEvent event) {
        UUID meetingId = event.getMeeting() == null ? null : event.getMeeting().getId();
        return new UserEventResponse(
                event.getId(),
                event.getUser().getId(),
                meetingId,
                event.getStartTime(),
                event.getEndTime()
        );
    }
}
