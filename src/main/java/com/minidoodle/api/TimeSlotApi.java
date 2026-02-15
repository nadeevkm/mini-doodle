package com.minidoodle.api;

import com.minidoodle.api.dto.TimeSlotCreateRequest;
import com.minidoodle.api.dto.TimeSlotResponse;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.api.dto.TimeSlotUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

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

    @Operation(summary = "List declared time slots")
    @GetMapping("/users/{userId}/slots")
    ResponseEntity<List<TimeSlotResponse>> listTimeSlots(
            @PathVariable UUID userId,
            @Parameter(description = "Start time (UTC)") @RequestParam(required = false) Instant from,
            @Parameter(description = "End time (UTC)") @RequestParam(required = false) Instant to,
            @Parameter(description = "Slot status") @RequestParam(required = false) TimeSlotStatus status);
}

