package com.minidoodle.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minidoodle.api.controller.TimeSlotController;
import com.minidoodle.api.dto.TimeSlotCreateRequest;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.service.TimeSlotService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TimeSlotController.class)
class TimeSlotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TimeSlotService timeSlotService;

    @Test
    void createTimeSlotReturnsCreated() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "slot-user@example.com", "Slot User");
        TimeSlot slot = new TimeSlot(UUID.randomUUID(), user,
                Instant.parse("2026-02-15T10:00:00Z"),
                Instant.parse("2026-02-15T11:00:00Z"),
                TimeSlotStatus.FREE,
                null);

        given(timeSlotService.createSlot(eq(userId), any(), any(), eq(TimeSlotStatus.FREE)))
                .willReturn(slot);

        TimeSlotCreateRequest request = new TimeSlotCreateRequest(
                Instant.parse("2026-02-15T10:00:00Z"),
                Instant.parse("2026-02-15T11:00:00Z"),
                TimeSlotStatus.FREE
        );

        mockMvc.perform(post("/users/{userId}/slots", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId.toString()));
    }
}
