package com.minidoodle.api;

import com.minidoodle.api.dto.TimeSlotCreateRequest;
import com.minidoodle.api.dto.TimeSlotResponse;
import com.minidoodle.api.dto.TimeSlotUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Tag(name = "Time Slots")
@RequestMapping
public interface TimeSlotApi {

    @Operation(summary = "Create a time slot")
    @PostMapping("/users/{userId}/slots")
    ResponseEntity<TimeSlotResponse> createTimeSlot(
            @PathVariable UUID userId,
            @Valid @RequestBody TimeSlotCreateRequest request);

    @Operation(summary = "Update a time slot")
    @PatchMapping("/users/{userId}/slots/{slotId}")
    ResponseEntity<TimeSlotResponse> updateTimeSlot(
            @PathVariable UUID userId,
            @PathVariable UUID slotId,
            @Valid @RequestBody TimeSlotUpdateRequest request);

    @Operation(summary = "Delete a time slot")
    @DeleteMapping("/users/{userId}/slots/{slotId}")
    ResponseEntity<Void> deleteTimeSlot(
            @PathVariable UUID userId,
            @PathVariable UUID slotId);
}
