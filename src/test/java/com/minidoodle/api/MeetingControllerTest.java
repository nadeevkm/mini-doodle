package com.minidoodle.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minidoodle.api.controller.MeetingController;
import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.service.MeetingService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MeetingController.class)
class MeetingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MeetingService meetingService;

    @Test
    void createMeetingReturnsCreated() throws Exception {
        UUID organizerId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();
        User organizer = new User(organizerId, "organizer@example.com", "Organizer");
        Meeting meeting = new Meeting(
                meetingId,
                organizer,
                slotId,
                "Planning",
                null,
                Instant.parse("2026-02-15T10:00:00Z"),
                Instant.parse("2026-02-15T11:00:00Z"),
                Instant.parse("2026-02-15T09:00:00Z")
        );
        meeting.setParticipants(Set.of());

        given(meetingService.bookMeeting(any())).willReturn(meeting);
        given(meetingService.getMeeting(eq(meetingId))).willReturn(meeting);

        MeetingRequest request = new MeetingRequest(
                organizerId,
                slotId,
                "Planning",
                null,
                List.of(UUID.randomUUID())
        );

        mockMvc.perform(post("/meetings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(meetingId.toString()));
    }
}
