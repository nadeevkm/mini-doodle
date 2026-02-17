package com.minidoodle.integration;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.domain.service.TimeSlotService;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotExclusionConstraintTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TimeSlotService timeSlotService;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void overlappingSlotsForSameUserFailViaService() {
        User user = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("slot-user"), "Slot User"));
        Instant start = Instant.parse("2026-02-15T10:00:00Z");
        Instant end = Instant.parse("2026-02-15T11:00:00Z");

        // First slot created via service - succeeds
        TimeSlot slot1 = timeSlotService.createSlot(user.getId(), start, end, TimeSlotStatus.FREE);
        assert slot1 != null;

        // Second overlapping slot - should fail due to advisory lock check
        Instant start2 = Instant.parse("2026-02-15T10:30:00Z");
        Instant end2 = Instant.parse("2026-02-15T11:30:00Z");

        assertThatThrownBy(() -> timeSlotService.createSlot(user.getId(), start2, end2, TimeSlotStatus.FREE))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlaps with existing slot");
    }
}
