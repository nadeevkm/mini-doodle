package com.minidoodle.api;

import com.minidoodle.api.dto.AggregateAvailabilityResponse;
import com.minidoodle.api.dto.AvailabilityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Availability")
@RequestMapping
public interface AvailabilityApi {

    @Operation(summary = "Get user availability")
    @GetMapping("/users/{userId}/availability")
    ResponseEntity<AvailabilityResponse> getUserAvailability(
            @PathVariable UUID userId,
            @Parameter(description = "Start time (UTC)") @RequestParam Instant from,
            @Parameter(description = "End time (UTC)") @RequestParam Instant to);

    @Operation(summary = "Get aggregate availability")
    @GetMapping("/availability/aggregate")
    ResponseEntity<AggregateAvailabilityResponse> getAggregateAvailability(
            @RequestParam List<UUID> userIds,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @Parameter(description = "Include common free windows")
            @RequestParam(required = false) Boolean includeCommonFreeWindows);
}

