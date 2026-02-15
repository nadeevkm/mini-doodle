package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Availability response")
public record AvailabilityResponse(
        List<TimeSlotResponse> declaredFreeSlots,
        List<TimeSlotResponse> declaredBusySlots,
        List<UserEventResponse> userEvents,
        List<TimeWindowResponse> effectiveFreeWindows
) {}
