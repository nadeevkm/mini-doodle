package com.minidoodle.domain.service;

import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.UserEvent;
import java.util.List;

public record UserCalendar(
        List<TimeSlot> declaredFreeSlots,
        List<TimeSlot> declaredBusySlots,
        List<UserEvent> userEvents,
        List<Interval> effectiveFreeWindows
) {}

