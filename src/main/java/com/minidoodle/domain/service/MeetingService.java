package com.minidoodle.domain.service;

import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.exceptions.NotFoundException;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.MeetingRepository;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final UserEventRepository userEventRepository;
    private final UserRepository userRepository;

    public MeetingService(MeetingRepository meetingRepository,
                          TimeSlotRepository timeSlotRepository,
                          UserEventRepository userEventRepository,
                          UserRepository userRepository) {
        this.meetingRepository = meetingRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.userEventRepository = userEventRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    @Timed(value = "meeting.booking.duration", description = "Time spent booking a meeting")
    @Counted(value = "meeting.booking.conflict", description = "Meeting booking conflicts", recordFailuresOnly = true)
    public Meeting bookMeeting(MeetingRequest request) {
        TimeSlot organizerSlot = timeSlotRepository.findByIdForUpdate(request.organizerSlotId())
                .orElseThrow(() -> new NotFoundException("Organizer slot not found"));

        if (organizerSlot.getStatus() != TimeSlotStatus.FREE || organizerSlot.getMeetingId() != null) {
            throw new ConflictException("Organizer slot is not available");
        }

        User organizer = organizerSlot.getUser();
        Instant start = organizerSlot.getStartTime();
        Instant end = organizerSlot.getEndTime();

        List<UUID> participantIds = request.participantIds() == null ? List.of() : request.participantIds();
        validateUserCalendar(request.organizerId(), start, end);
        for (UUID participantId : participantIds) {
            validateUserCalendar(participantId, start, end);
        }

        Set<User> participants = new HashSet<>(userRepository.findAllById(participantIds));
        if (participants.size() != participantIds.size()) {
            throw new NotFoundException("Participant not found");
        }

        Meeting meeting = new Meeting(
                UUID.randomUUID(),
                organizer,
                organizerSlot.getId(),
                request.title(),
                request.description(),
                start,
                end,
                Instant.now()
        );
        meeting.setParticipants(participants);

        try {
            meetingRepository.save(meeting);
            organizerSlot.setStatus(TimeSlotStatus.BUSY);
            organizerSlot.setMeetingId(meeting.getId());
            timeSlotRepository.save(organizerSlot);

            Set<User> attendees = new HashSet<>(participants);
            attendees.add(organizer);
            for (User attendee : attendees) {
                UserEvent event = new UserEvent(UUID.randomUUID(), attendee, meeting, start, end);
                userEventRepository.saveAndFlush(event);
            }

            return meeting;
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Meeting conflicts with existing schedules", ex);
        }
    }

    private void validateUserCalendar(UUID userId, Instant start, Instant end) {
        boolean hasAvailableFreeInterval = timeSlotRepository
                .hasAvailableFreeInterval(userId, start, end);
        if (!hasAvailableFreeInterval) {
            throw new ConflictException("User lacks free coverage");
        }

        List<TimeSlot> busySlots = timeSlotRepository.findOverlappingBusySlots(userId, start, end);
        if (!busySlots.isEmpty()) {
            throw new ConflictException("User has a busy slot overlap");
        }

        List<UserEvent> overlaps = userEventRepository.findOverlappingEvents(userId, start, end);
        if (!overlaps.isEmpty()) {
            throw new ConflictException("User has a meeting conflict");
        }
    }

    @Transactional(readOnly = true)
    public Meeting getMeeting(UUID meetingId) {
        return meetingRepository.findById(meetingId)
                .orElseThrow(() -> new NotFoundException("Meeting not found"));
    }

    @Transactional
    public void cancelMeeting(UUID userId, UUID meetingId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new NotFoundException("Meeting not found"));

        if (!meeting.getOrganizerUser().getId().equals(userId)) {
            throw new ConflictException("Only the meeting organizer can cancel the meeting");
        }

        List<UserEvent> events = userEventRepository.findByMeetingId(meetingId);
        userEventRepository.deleteAll(events);

        TimeSlot organizerSlot = timeSlotRepository.findById(meeting.getOrganizerSlotId())
                .orElseThrow(() -> new NotFoundException("Organizer slot not found"));
        organizerSlot.setStatus(TimeSlotStatus.FREE);
        organizerSlot.setMeetingId(null);
        timeSlotRepository.save(organizerSlot);

        meetingRepository.delete(meeting);
    }
}
