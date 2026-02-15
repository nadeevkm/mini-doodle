package com.minidoodle.api;

import com.minidoodle.api.dto.CalendarResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Calendar")
@RequestMapping
public interface CalendarApi {

    @Operation(summary = "Get user calendar")
    @GetMapping("/users/{userId}/calendar")
    ResponseEntity<CalendarResponse> getUserCalendar(
            @PathVariable UUID userId,
            @Parameter(description = "Start time (UTC)") @RequestParam Instant from,
            @Parameter(description = "End time (UTC)") @RequestParam Instant to);
}
