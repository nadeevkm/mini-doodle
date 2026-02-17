package com.minidoodle.domain.model;

import java.util.List;

public record UserCalendar(
        List<TimeSlot> declaredFreeSlots,
        List<TimeSlot> declaredBusySlots,
        List<UserEvent> userEvents,
        List<Interval> effectiveFreeWindows
) {}

