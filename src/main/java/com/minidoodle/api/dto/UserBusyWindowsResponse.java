package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Per-user busy windows")
public record UserBusyWindowsResponse(
        UUID userId,
        List<TimeWindowResponse> busyWindows
) {}
