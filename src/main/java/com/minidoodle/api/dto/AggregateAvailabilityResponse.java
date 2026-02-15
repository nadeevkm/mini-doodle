package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Aggregate availability response")
public record AggregateAvailabilityResponse(
        List<UserBusyWindowsResponse> users,
        List<TimeWindowResponse> commonFreeWindows
) {}
