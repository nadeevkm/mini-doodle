package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.exceptions.NotFoundException;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class MeetingValidator {

    private final TimeSlotRepository timeSlotRepository;
    private final UserEventRepository userEventRepository;
    private final UserRepository userRepository;

    public MeetingValidator(TimeSlotRepository timeSlotRepository,
                            UserEventRepository userEventRepository,
                            UserRepository userRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.userEventRepository = userEventRepository;
        this.userRepository = userRepository;
    }

    void validateCalendarsForBookMeeting(TimeSlot currentOrganizerSlot,
                                         Set<UUID> allParticipants,
                                         Instant start,
                                         Instant end) {
        if (currentOrganizerSlot.getStatus() != TimeSlotStatus.FREE
                || currentOrganizerSlot.getMeetingId() != null) {
            throw new ConflictException("Organizer slot is not available");
        }

        for (UUID participantId : allParticipants) {
            validateUserCalendarForBookMeeting(participantId, start, end);
        }
    }

    private void validateUserCalendarForBookMeeting(UUID userId, Instant start, Instant end) {
        boolean hasAvailableFreeInterval = timeSlotRepository
                .hasAvailableFreeInterval(userId, start, end);
        if (!hasAvailableFreeInterval) {
            throw new ConflictException("User lacks free coverage for the meeting interval");
        }

        List<TimeSlot> busySlots = timeSlotRepository.findOverlappingBusySlots(userId, start, end);
        if (!busySlots.isEmpty()) {
            throw new ConflictException("User has overlapping busy slots");
        }

        List<UserEvent> overlaps = userEventRepository.findOverlappingEvents(userId, start, end);
        if (!overlaps.isEmpty()) {
            throw new ConflictException("User has conflicting meetings");
        }
    }

    Set<User> validateParticipants(Set<UUID> allParticipants) {
        Set<User> participants = new HashSet<>(userRepository.findAllById(allParticipants));
        if (participants.size() != allParticipants.size()) {
            throw new NotFoundException("Participant not found");
        }
        return participants;
    }
}
