package com.minidoodle.testsupport.booking;

import java.util.List;
import java.util.UUID;

public record BookingRequest(
        UUID organizerId,
        UUID organizerSlotId,
        String title,
        String description,
        List<UUID> participantIds
) {}

