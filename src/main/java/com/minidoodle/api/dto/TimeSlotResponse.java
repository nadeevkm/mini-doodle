package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Time slot response")
public record TimeSlotResponse(
        UUID id,
        UUID userId,
        Instant startTime,
        Instant endTime,
        TimeSlotStatus status,
        UUID meetingId
) {}
