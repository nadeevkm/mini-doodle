package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Update time slot request")
public record TimeSlotUpdateRequest(
        Instant startTime,
        Instant endTime,
        TimeSlotStatus status
) {}
