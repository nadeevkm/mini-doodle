package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "User event")
public record UserEventResponse(
        UUID id,
        UUID userId,
        UUID meetingId,
        Instant startTime,
        Instant endTime
) {}
