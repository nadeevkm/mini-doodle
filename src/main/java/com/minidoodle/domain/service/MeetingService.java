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
import com.minidoodle.domain.repository.lock.LockProvider;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final UserEventRepository userEventRepository;
    private final LockProvider lockProvider;
    private final MeetingValidator meetingValidator;

    public MeetingService(MeetingRepository meetingRepository,
                          TimeSlotRepository timeSlotRepository,
                          UserEventRepository userEventRepository,
                          LockProvider lockProvider,
                          MeetingValidator meetingValidator) {
        this.meetingRepository = meetingRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.userEventRepository = userEventRepository;
        this.lockProvider = lockProvider;
        this.meetingValidator = meetingValidator;
    }

    @Transactional
    @Timed(value = "meeting.booking.duration", description = "Time spent booking a meeting")
    @Counted(value = "meeting.booking.conflict", description = "Meeting booking conflicts", recordFailuresOnly = true)
    public Meeting bookMeeting(MeetingRequest request) {
        TimeSlot organizerSlot = timeSlotRepository.findById(request.organizerSlotId())
                .orElseThrow(() -> new NotFoundException("Organizer slot not found"));

        User organizer = organizerSlot.getUser();
        Instant start = organizerSlot.getStartTime();
        Instant end = organizerSlot.getEndTime();

        Set<UUID> allParticipants = new HashSet<>(request.participantIds());
        allParticipants.add(organizer.getId());

        lockProvider.lockUsersHourBuckets(allParticipants, start, end);

        TimeSlot currentOrganizerSlot = timeSlotRepository.findById(request.organizerSlotId())
                .orElseThrow(() -> new NotFoundException("Organizer slot not found"));

        meetingValidator.validateCalendarsForBookMeeting(currentOrganizerSlot, allParticipants, start, end);

        Set<User> participants = meetingValidator.validateParticipants(allParticipants);

        Meeting meeting = new Meeting(
                UUID.randomUUID(),
                organizer,
                currentOrganizerSlot.getId(),
                request.title(),
                request.description(),
                start,
                end,
                Instant.now()
        );
        meeting.setParticipants(participants);

        meetingRepository.save(meeting);

        currentOrganizerSlot.setStatus(TimeSlotStatus.BUSY);
        currentOrganizerSlot.setMeetingId(meeting.getId());
        timeSlotRepository.save(currentOrganizerSlot);

        for (User attendee : participants) {
            UserEvent event = new UserEvent(UUID.randomUUID(), attendee, meeting, start, end);
            userEventRepository.save(event);
        }

        return meeting;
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
