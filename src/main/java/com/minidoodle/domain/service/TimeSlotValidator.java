package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.model.Interval;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TimeSlotValidator {

    private final TimeSlotRepository timeSlotRepository;
    private final UserEventRepository userEventRepository;

    public TimeSlotValidator(TimeSlotRepository timeSlotRepository,
                             UserEventRepository userEventRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.userEventRepository = userEventRepository;
    }

    void validateOwnership(TimeSlot slot, UUID userId) {
        if (!slot.getUser().getId().equals(userId)) {
            throw new ConflictException("Cannot modify another user's time slot");
        }
    }

    void validateNotLinkedToMeeting(TimeSlot slot, String message) {
        if (slot.getMeetingId() != null) {
            throw new ConflictException(message);
        }
    }

    void validateNoOverlappingSlots(UUID userId, Instant start, Instant end, UUID slotId) {
        List<TimeSlot> overlappingSlots = timeSlotRepository.findOverlappingSlots(userId, start, end);
        boolean hasOtherOverlaps = overlappingSlots.stream()
                .anyMatch(overlap -> !overlap.getId().equals(slotId));
        if (hasOtherOverlaps) {
            throw new ConflictException("Time slot overlaps with existing slot");
        }
    }

    void validateNoOverlapsWithExistingEvents(UUID userId,
                                              Instant oldStart,
                                              Instant oldEnd,
                                              Instant updatedStart,
                                              Instant updatedEnd,
                                              TimeSlotStatus currentStatus,
                                              TimeSlotStatus updatedStatus) {

        Interval oldInterval = new Interval(oldStart, oldEnd);
        Interval newInterval = new Interval(updatedStart, updatedEnd);
        List<Interval> removed = IntervalUtils.calculateRemoved(oldInterval, newInterval);

        for (Interval removedPortion : removed) {
            List<UserEvent> conflictingEvents = userEventRepository.findOverlappingEvents(
                    userId,
                    removedPortion.start(),
                    removedPortion.end()
            );
            if (!conflictingEvents.isEmpty()) {
                throw new ConflictException("Overlaps with existing user event");
            }
        }

    }


    void validateNoOverlappingEvents(UUID userId,
                                     Instant updatedStart,
                                     Instant updatedEnd) {
        List<UserEvent> conflictingEvents = userEventRepository.findOverlappingEvents(userId, updatedStart, updatedEnd);
        if (!conflictingEvents.isEmpty()) {
            throw new ConflictException("Overlaps with existing user event");
        }
    }

    void validateInterval(Instant start, Instant end) {
        if (!start.isBefore(end)) {
            throw new ConflictException("Invalid time slot: startTime must be before endTime");
        }
    }
}
