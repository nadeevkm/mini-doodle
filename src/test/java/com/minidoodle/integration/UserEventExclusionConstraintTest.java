package com.minidoodle.integration;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.MeetingRepository;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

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

    @Test
    void overlappingUserEventsForSameUserFail() {
        User targetUser = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("event-user"), "Event User"));
        User organizer1 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer One"));
        User organizer2 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer Two"));
        Instant start = Instant.parse("2026-02-15T10:00:00Z");
        Instant end = Instant.parse("2026-02-15T11:00:00Z");

        Meeting meeting1 = createMeeting(organizer1, start, end);
        UserEvent event1 = new UserEvent(UUID.randomUUID(), targetUser, meeting1, start, end);
        userEventRepository.saveAndFlush(event1);

        Meeting meeting2 = createMeeting(organizer2, start.plusSeconds(900), end.plusSeconds(900));
        UserEvent event2 = new UserEvent(UUID.randomUUID(), targetUser, meeting2, start.plusSeconds(900), end.plusSeconds(900));

        assertThatThrownBy(() -> userEventRepository.saveAndFlush(event2))
                .isInstanceOf(DataIntegrityViolationException.class);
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
