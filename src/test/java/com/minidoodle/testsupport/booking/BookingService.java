package com.minidoodle.testsupport.booking;

import java.util.UUID;

public interface BookingService {
    UUID bookMeeting(BookingRequest request);
}

