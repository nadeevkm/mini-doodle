package com.minidoodle.domain.service;

import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.exceptions.NotFoundException;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final UserRepository userRepository;

    public TimeSlotService(TimeSlotRepository timeSlotRepository, UserRepository userRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TimeSlot createSlot(UUID userId, Instant startTime, Instant endTime, TimeSlotStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        TimeSlot slot = new TimeSlot(UUID.randomUUID(), user, startTime, endTime, status, null);
        try {
            return timeSlotRepository.saveAndFlush(slot);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Time slot overlaps with existing slot", ex);
        }
    }

    @Transactional
    public TimeSlot updateSlot(UUID userId, UUID slotId, Optional<Instant> startTime, Optional<Instant> endTime, Optional<TimeSlotStatus> status) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        if (!slot.getUser().getId().equals(userId)) {
            throw new ConflictException("Cannot modify another user's time slot");
        }

        if (slot.getMeetingId() != null) {
            throw new ConflictException("Cannot change time of slot linked to a meeting");
        }

        startTime.ifPresent(slot::setStartTime);
        endTime.ifPresent(slot::setEndTime);
        status.ifPresent(slot::setStatus);

        try {
            return timeSlotRepository.saveAndFlush(slot);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Time slot overlaps with existing slot", ex);
        }
    }

    @Transactional
    public void deleteSlot(UUID userId, UUID slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));

        if (!slot.getUser().getId().equals(userId)) {
            throw new ConflictException("Cannot delete another user's time slot");
        }

        if (slot.getMeetingId() != null) {
            throw new ConflictException("Cannot delete slot linked to a meeting");
        }

        timeSlotRepository.delete(slot);
    }
}
