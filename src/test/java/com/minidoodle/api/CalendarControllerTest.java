package com.minidoodle.api;

import com.minidoodle.api.controller.CalendarController;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.service.CalendarService;
import com.minidoodle.domain.service.UserCalendar;
import com.minidoodle.domain.service.Interval;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CalendarController.class)
class CalendarControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CalendarService calendarService;

    @Test
    void getAvailabilityReturnsOk() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "avail@example.com", "Avail User");
        TimeSlot freeSlot = new TimeSlot(UUID.randomUUID(), user,
                Instant.parse("2026-02-15T10:00:00Z"),
                Instant.parse("2026-02-15T11:00:00Z"),
                TimeSlotStatus.FREE,
                null);
        com.minidoodle.domain.model.Meeting meeting = new com.minidoodle.domain.model.Meeting(
                UUID.randomUUID(),
                user,
                freeSlot.getId(),
                "Check-in",
                null,
                Instant.parse("2026-02-15T11:30:00Z"),
                Instant.parse("2026-02-15T12:00:00Z"),
                Instant.parse("2026-02-15T09:00:00Z")
        );
        UserEvent event = new UserEvent(UUID.randomUUID(), user, meeting,
                Instant.parse("2026-02-15T11:30:00Z"),
                Instant.parse("2026-02-15T12:00:00Z"));

        UserCalendar snapshot = new UserCalendar(
                List.of(freeSlot),
                List.of(),
                List.of(event),
                List.of(new Interval(
                        Instant.parse("2026-02-15T10:00:00Z"),
                        Instant.parse("2026-02-15T11:00:00Z")))
        );

        given(calendarService.getCalendar(eq(userId), any(), any())).willReturn(snapshot);

        mockMvc.perform(get("/users/{userId}/calendar", userId)
                        .param("from", "2026-02-15T09:00:00Z")
                        .param("to", "2026-02-15T13:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.declaredFreeSlots[0].id").value(freeSlot.getId().toString()));
    }
}
