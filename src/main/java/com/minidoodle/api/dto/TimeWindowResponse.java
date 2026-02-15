package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Time window")
public record TimeWindowResponse(
        Instant startTime,
        Instant endTime
) {}
