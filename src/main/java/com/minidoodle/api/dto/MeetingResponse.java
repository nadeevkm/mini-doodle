package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Meeting response")
public record MeetingResponse(
        UUID id,
        UUID organizerId,
        UUID organizerSlotId,
        String title,
        String description,
        List<UUID> participantIds,
        Instant startTime,
        Instant endTime
) {}
