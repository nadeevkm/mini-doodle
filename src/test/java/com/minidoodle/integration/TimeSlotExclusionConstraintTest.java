package com.minidoodle.integration;

import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.TimeSlotStatus;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotExclusionConstraintTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void overlappingSlotsForSameUserFail() {
        User user = userRepository.save(new User(UUID.randomUUID(), "slot-user@example.com", "Slot User"));
        Instant start = Instant.parse("2026-02-15T10:00:00Z");
        Instant end = Instant.parse("2026-02-15T11:00:00Z");

        TimeSlot slot1 = new TimeSlot(UUID.randomUUID(), user, start, end, TimeSlotStatus.FREE, null);
        timeSlotRepository.saveAndFlush(slot1);

        TimeSlot slot2 = new TimeSlot(UUID.randomUUID(), user, start.plusSeconds(1800), end.plusSeconds(1800), TimeSlotStatus.FREE, null);

        assertThatThrownBy(() -> timeSlotRepository.saveAndFlush(slot2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

