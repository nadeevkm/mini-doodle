package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.exceptions.NotFoundException;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.domain.repository.lock.LockProvider;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final UserRepository userRepository;
    private final LockProvider lockProvider;
    private final TimeSlotValidator timeSlotValidator;

    public TimeSlotService(TimeSlotRepository timeSlotRepository,
                           UserRepository userRepository,
                           LockProvider lockProvider,
                           TimeSlotValidator timeSlotValidator) {
        this.timeSlotRepository = timeSlotRepository;
        this.userRepository = userRepository;
        this.lockProvider = lockProvider;
        this.timeSlotValidator = timeSlotValidator;
    }

    @Transactional
    @Timed(value = "slot.create.duration", description = "Time spent creating a time slot")
    public TimeSlot createSlot(UUID userId, Instant startTime, Instant endTime, TimeSlotStatus status) {
        timeSlotValidator.validateInterval(startTime, endTime);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        lockProvider.lockUserHourBuckets(userId, startTime, endTime);

        List<TimeSlot> overlappingSlots = timeSlotRepository.findOverlappingSlots(userId, startTime, endTime);
        if (!overlappingSlots.isEmpty()) {
            throw new ConflictException("Time slot overlaps with existing slot");
        }

        TimeSlot slot = new TimeSlot(UUID.randomUUID(), user, startTime, endTime, status, null);
        return timeSlotRepository.saveAndFlush(slot);
    }

    @Transactional
    @Timed(value = "slot.update.duration", description = "Time spent updating a time slot")
    @Counted(value = "slot.update.conflict", description = "Time slot updates conflicts", recordFailuresOnly = true)
    public TimeSlot updateSlot(UUID userId, UUID slotId, Optional<Instant> newStartTime, Optional<Instant> newEndTime, Optional<TimeSlotStatus> newStatus) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        timeSlotValidator.validateOwnership(slot, userId);
        timeSlotValidator.validateNotLinkedToMeeting(slot, "Cannot change time of slot linked to a meeting");

        Instant oldStart = slot.getStartTime();
        Instant oldEnd = slot.getEndTime();
        Instant updatedStart = newStartTime.orElse(oldStart);
        Instant updatedEnd = newEndTime.orElse(oldEnd);
        TimeSlotStatus updatedStatus = newStatus.orElse(slot.getStatus());

        timeSlotValidator.validateInterval(updatedStart, updatedEnd);

        Instant lockStart = oldStart.isBefore(updatedStart) ? oldStart : updatedStart;
        Instant lockEnd = oldEnd.isAfter(updatedEnd) ? oldEnd : updatedEnd;
        lockProvider.lockUserHourBuckets(userId, lockStart, lockEnd);

        TimeSlot currentSlot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        timeSlotValidator.validateNotLinkedToMeeting(currentSlot, "Cannot change time of slot linked to a meeting");

        timeSlotValidator.validateNoOverlappingSlots(userId, updatedStart, updatedEnd, slotId);
        if (slot.getStatus() == TimeSlotStatus.FREE || updatedStatus == TimeSlotStatus.FREE) {
            timeSlotValidator.validateNoOverlapsWithExistingEvents(
                    userId,
                    oldStart,
                    oldEnd,
                    updatedStart,
                    updatedEnd,
                    currentSlot.getStatus(),
                    updatedStatus
            );
        }
        if (updatedStatus == TimeSlotStatus.BUSY) {
            timeSlotValidator.validateNoOverlappingEvents(userId, updatedStart, updatedEnd);
        }

        currentSlot.setStartTime(updatedStart);
        currentSlot.setEndTime(updatedEnd);
        currentSlot.setStatus(updatedStatus);

        return timeSlotRepository.saveAndFlush(currentSlot);
    }

    @Transactional
    @Timed(value = "slot.delete.duration", description = "Time spent deleting a time slot")
    public void deleteSlot(UUID userId, UUID slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        timeSlotValidator.validateOwnership(slot, userId);
        timeSlotValidator.validateNotLinkedToMeeting(slot, "Cannot delete slot linked to a meeting");

        lockProvider.lockUserHourBuckets(userId, slot.getStartTime(), slot.getEndTime());

        TimeSlot currentSlot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        timeSlotValidator.validateNotLinkedToMeeting(currentSlot, "Cannot delete slot linked to a meeting");

        if (currentSlot.getStatus() == TimeSlotStatus.FREE) {
            timeSlotValidator.validateNoOverlappingEvents(
                    userId,
                    currentSlot.getStartTime(),
                    currentSlot.getEndTime()
            );
        }

        timeSlotRepository.delete(currentSlot);
    }
}
