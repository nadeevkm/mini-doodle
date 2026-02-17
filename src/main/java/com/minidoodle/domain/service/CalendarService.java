package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import io.micrometer.core.annotation.Timed;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CalendarService {

    private final TimeSlotRepository timeSlotRepository;
    private final UserEventRepository userEventRepository;

    public CalendarService(TimeSlotRepository timeSlotRepository,
                           UserEventRepository userEventRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.userEventRepository = userEventRepository;
    }

    @Timed(value = "availability.query.duration", description = "Time spent querying a user's availability/calendar")
    public UserCalendar getCalendar(UUID userId, Instant from, Instant to) {
        List<TimeSlot> declaredFree = timeSlotRepository.findByUserIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                userId, TimeSlotStatus.FREE, to, from);
        List<TimeSlot> declaredBusy = timeSlotRepository.findByUserIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                userId, TimeSlotStatus.BUSY, to, from);
        List<UserEvent> userEvents = userEventRepository.findOverlappingEvents(userId, from, to);

        List<Interval> busyIntervals = new ArrayList<>();
        for (TimeSlot slot : declaredBusy) {
            busyIntervals.add(new Interval(slot.getStartTime(), slot.getEndTime()));
        }
        for (UserEvent event : userEvents) {
            busyIntervals.add(new Interval(event.getStartTime(), event.getEndTime()));
        }

        List<Interval> freeIntervals = new ArrayList<>();
        for (TimeSlot slot : declaredFree) {
            freeIntervals.add(new Interval(slot.getStartTime(), slot.getEndTime()));
        }

        List<Interval> mergedBusy = IntervalUtils.mergeBusyIntervals(busyIntervals);
        List<Interval> effectiveFree = IntervalUtils.subtractBusyFromFree(freeIntervals, mergedBusy);

        return new UserCalendar(declaredFree, declaredBusy, userEvents, effectiveFree);
    }
}
