package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.model.Interval;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.UserCalendar;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import io.micrometer.core.annotation.Timed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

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
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public UserCalendar getCalendar(UUID userId, Instant from, Instant to) {
        List<TimeSlot> overlappingSlots = timeSlotRepository.findOverlappingSlots(userId, from, to);
        List<UserEvent> userEvents = userEventRepository.findOverlappingEvents(userId, from, to);

        List<TimeSlot> declaredFree = overlappingSlots.stream()
                .filter(slot -> slot.getStatus() == TimeSlotStatus.FREE)
                .toList();
        List<TimeSlot> declaredBusy = overlappingSlots.stream()
                .filter(slot -> slot.getStatus() == TimeSlotStatus.BUSY)
                .toList();

        List<Interval> busyIntervals = Stream.concat(
                        declaredBusy.stream().map(slot -> new Interval(slot.getStartTime(), slot.getEndTime())),
                        userEvents.stream().map(event -> new Interval(event.getStartTime(), event.getEndTime()))
                )
                .toList();

        List<Interval> freeIntervals = declaredFree.stream()
                .map(slot -> new Interval(slot.getStartTime(), slot.getEndTime()))
                .toList();

        List<Interval> mergedBusy = IntervalUtils.mergeOverlapping(busyIntervals);
        List<Interval> effectiveFree = IntervalUtils.subtract(freeIntervals, mergedBusy);

        return new UserCalendar(declaredFree, declaredBusy, userEvents, effectiveFree);
    }
}
