package com.minidoodle.api.controller.exception;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error response")
public record ErrorResponse(
        String code,
        String message
) {}
