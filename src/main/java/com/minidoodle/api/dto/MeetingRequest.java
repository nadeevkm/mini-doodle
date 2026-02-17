package com.minidoodle.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

@Schema(description = "Create meeting request")
public record MeetingRequest(
        @NotNull UUID organizerId,
        @NotNull UUID organizerSlotId,
        @NotBlank String title,
        String description,
        @NotNull @NotEmpty List<UUID> participantIds
) {}

