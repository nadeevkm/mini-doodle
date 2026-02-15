package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

@Schema(description = "Create time slot request")
public record TimeSlotCreateRequest(
        @NotNull Instant startTime,
        @NotNull Instant endTime,
        @Schema(defaultValue = "FREE") TimeSlotStatus status
) {}
