package com.minidoodle.integration;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.MeetingRepository;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.domain.service.TimeSlotService;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserEventExclusionConstraintTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private UserEventRepository userEventRepository;

    @Autowired
    private TimeSlotService timeSlotService;

    @Test
    void overlappingUserEventsForSameUserFailViaBooking() {
        User targetUser = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("event-user"), "Event User"));
        User organizer1 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("org1"), "Organizer One"));
        User organizer2 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("org2"), "Organizer Two"));

        Instant start1 = Instant.parse("2026-02-15T10:00:00Z");
        Instant end1 = Instant.parse("2026-02-15T11:00:00Z");
        Instant start2 = Instant.parse("2026-02-15T10:30:00Z");
        Instant end2 = Instant.parse("2026-02-15T11:30:00Z");

        // Create first meeting and user_event
        Meeting meeting1 = createMeeting(organizer1, start1, end1);
        UserEvent event1 = new UserEvent(UUID.randomUUID(), targetUser, meeting1, start1, end1);
        userEventRepository.saveAndFlush(event1);

        // Create second organizer's slot
        TimeSlot slot2 = timeSlotService.createSlot(organizer2.getId(), start2, end2, TimeSlotStatus.FREE);

        // Create target user's slot covering the time
        timeSlotService.createSlot(targetUser.getId(), start1.minusSeconds(1800), end2.plusSeconds(1800), TimeSlotStatus.FREE);

        // Attempting to book second meeting with overlapping time should fail
        // because the user_event from meeting1 overlaps with the requested booking interval
        assertThatThrownBy(() ->
            timeSlotService.createSlot(targetUser.getId(), start2, end2, TimeSlotStatus.FREE))
                .isInstanceOf(ConflictException.class);
    }

    private Meeting createMeeting(User organizer, Instant start, Instant end) {
        TimeSlot slot = new TimeSlot(UUID.randomUUID(), organizer, start, end, TimeSlotStatus.FREE, null);
        timeSlotRepository.saveAndFlush(slot);

        Meeting meeting = new Meeting(
                UUID.randomUUID(),
                organizer,
                slot.getId(),
                "Test Meeting",
                null,
                start,
                end,
                Instant.parse("2026-02-15T09:00:00Z")
        );
        return meetingRepository.saveAndFlush(meeting);
    }
}
