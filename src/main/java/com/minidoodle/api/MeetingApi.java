package com.minidoodle.api;

import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.api.dto.MeetingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Meetings")
@RequestMapping
public interface MeetingApi {

    @Operation(summary = "Create a meeting")
    @PostMapping("/meetings")
    ResponseEntity<MeetingResponse> createMeeting(
            @Valid @RequestBody MeetingRequest request);

    @Operation(summary = "Get a meeting")
    @GetMapping("/meetings/{meetingId}")
    ResponseEntity<MeetingResponse> getMeeting(
            @PathVariable UUID meetingId);

    @Operation(summary = "Cancel a meeting")
    @DeleteMapping("/meetings/{meetingId}")
    ResponseEntity<Void> deleteMeeting(
            @PathVariable UUID meetingId,
            @RequestBody UUID userId);
}
