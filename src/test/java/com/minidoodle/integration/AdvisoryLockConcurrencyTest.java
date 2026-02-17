package com.minidoodle.integration;

import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.model.UserEvent;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.domain.service.MeetingService;
import com.minidoodle.domain.service.TimeSlotService;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.*;

/**
 * Concurrency tests for advisory lock-based overlap prevention.
 *
 * These tests validate that the advisory locking mechanism prevents race conditions
 * that would have been caught by EXCLUDE constraints.
 *
 * Key assertion: With advisory locks in place, concurrent operations on overlapping
 * time intervals should result in deterministic outcomes (one succeeds, others fail).
 */
class AdvisoryLockConcurrencyTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TimeSlotService timeSlotService;

    @Autowired
    private MeetingService meetingService;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private UserEventRepository userEventRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Test: Two concurrent slot creations for overlapping intervals.
     * Expected: Exactly one succeeds; the other fails with ConflictException.
     */
    @Test
    void testConcurrentSlotCreationOverlap() throws Exception {
        User user = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("concurrent-slot"), "Concurrent Slot User"));

        Instant start = Instant.parse("2026-02-20T10:00:00Z");
        Instant end = Instant.parse("2026-02-20T11:00:00Z");
        Instant start2 = Instant.parse("2026-02-20T10:30:00Z");
        Instant end2 = Instant.parse("2026-02-20T11:30:00Z");

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier barrier = new CyclicBarrier(2);

            executor.submit(() -> {
                try {
                    barrier.await(); // Synchronize start
                    timeSlotService.createSlot(user.getId(), start, end, TimeSlotStatus.FREE);
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    failureCount.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            executor.submit(() -> {
                try {
                    barrier.await(); // Synchronize start
                    timeSlotService.createSlot(user.getId(), start2, end2, TimeSlotStatus.FREE);
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    failureCount.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            executor.shutdown();
            boolean completed = executor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(completed).isTrue();

            // Exactly one should succeed
            assertThat(successCount.get()).isEqualTo(1);
            assertThat(failureCount.get()).isEqualTo(1);

            // Verify exactly one slot exists for this user
            List<TimeSlot> userSlots = timeSlotRepository.findAll().stream()
                    .filter(slot -> slot.getUser().getId().equals(user.getId()))
                    .toList();
            assertThat(userSlots).hasSize(1);
        }
    }

    /**
     * Test: Concurrent booking and slot update race.
     * Thread A: Attempts to book a meeting for an interval.
     * Thread B: Attempts to shrink the participant's FREE slot so it no longer covers the interval.
     * Expected: One coherent winner. Either:
     * - Booking succeeds and user_event is created; slot update fails (would remove coverage).
     * - Slot update succeeds first; booking fails (missing coverage).
     */
    @Test
    void testConcurrentBookingAndSlotUpdateRace() throws Exception {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));

        Instant meetingStart = Instant.parse("2026-02-20T10:00:00Z");
        Instant meetingEnd = Instant.parse("2026-02-20T11:00:00Z");

        // Create organizer's FREE slot for the meeting
        TimeSlot orgSlot = timeSlotService.createSlot(organizer.getId(), meetingStart, meetingEnd, TimeSlotStatus.FREE);

        // Create participant's FREE slot that initially covers the meeting
        Instant participantSlotStart = Instant.parse("2026-02-20T09:00:00Z");
        Instant participantSlotEnd = Instant.parse("2026-02-20T12:00:00Z");
        TimeSlot participantSlot = timeSlotService.createSlot(participant.getId(), participantSlotStart, participantSlotEnd, TimeSlotStatus.FREE);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        AtomicInteger bookingSuccess = new AtomicInteger(0);
        AtomicInteger bookingFailure = new AtomicInteger(0);
        AtomicInteger updateSuccess = new AtomicInteger(0);
        AtomicInteger updateFailure = new AtomicInteger(0);

        try {
            // Thread A: Attempt booking
            executor.submit(() -> {
                try {
                    barrier.await();
                    MeetingRequest request = new MeetingRequest(
                            organizer.getId(),
                            orgSlot.getId(),
                            "Test Meeting",
                            null,
                            List.of(participant.getId())
                    );
                    meetingService.bookMeeting(request);
                    bookingSuccess.incrementAndGet();
                } catch (ConflictException ex) {
                    bookingFailure.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            // Thread B: Attempt to shrink the participant's slot
            executor.submit(() -> {
                try {
                    barrier.await();
                    // Try to shrink slot to [09:00, 10:00), removing meeting coverage
                    Instant newEnd = Instant.parse("2026-02-20T10:00:00Z");
                    timeSlotService.updateSlot(participant.getId(), participantSlot.getId(),
                            Optional.empty(), Optional.of(newEnd), Optional.empty());
                    updateSuccess.incrementAndGet();
                } catch (ConflictException ex) {
                    updateFailure.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            executor.shutdown();
            boolean completed = executor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(completed).isTrue();

            // One of the two must succeed, not both
            int successTotal = bookingSuccess.get() + updateSuccess.get();
            assertThat(successTotal).isEqualTo(1);

            // Verify consistency: if booking succeeded, user_event exists and no update
            if (bookingSuccess.get() == 1) {
                List<UserEvent> events = userEventRepository.findOverlappingEvents(participant.getId(), meetingStart, meetingEnd);
                assertThat(events).isNotEmpty();
            }
            // If update succeeded, slot is now shorter
            if (updateSuccess.get() == 1) {
                TimeSlot updated = timeSlotRepository.findById(participantSlot.getId()).orElseThrow();
                assertThat(updated.getEndTime()).isBefore(meetingEnd);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * Test: Concurrent bookings for overlapping time with same participant.
     * Two organizers attempt to book meetings with the same participant for overlapping times.
     * Expected: Exactly one booking succeeds; the other fails due to user_event overlap.
     */
    @Test
    void testConcurrentBookingWithSameParticipant() throws Exception {
        User organizer1 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("org1"), "Organizer 1"));
        User organizer2 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("org2"), "Organizer 2"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("shared-participant"), "Shared Participant"));

        // Time slots for meetings
        Instant meeting1Start = Instant.parse("2026-02-20T10:00:00Z");
        Instant meeting1End = Instant.parse("2026-02-20T11:00:00Z");
        Instant meeting2Start = Instant.parse("2026-02-20T10:30:00Z");
        Instant meeting2End = Instant.parse("2026-02-20T11:30:00Z");

        // Create organizers' slots
        TimeSlot slot1 = timeSlotService.createSlot(organizer1.getId(), meeting1Start, meeting1End, TimeSlotStatus.FREE);
        TimeSlot slot2 = timeSlotService.createSlot(organizer2.getId(), meeting2Start, meeting2End, TimeSlotStatus.FREE);

        // Create participant's FREE slot covering both potential meetings
        TimeSlot participantSlot = timeSlotService.createSlot(participant.getId(), meeting1Start.minusSeconds(3600), meeting2End, TimeSlotStatus.FREE);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        try {
            // Booking 1
            executor.submit(() -> {
                try {
                    barrier.await();
                    MeetingRequest request = new MeetingRequest(
                            organizer1.getId(),
                            slot1.getId(),
                            "Meeting 1",
                            null,
                            List.of(participant.getId())
                    );
                    meetingService.bookMeeting(request);
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    failureCount.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            // Booking 2
            executor.submit(() -> {
                try {
                    barrier.await();
                    MeetingRequest request = new MeetingRequest(
                            organizer2.getId(),
                            slot2.getId(),
                            "Meeting 2",
                            null,
                            List.of(participant.getId())
                    );
                    meetingService.bookMeeting(request);
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    failureCount.incrementAndGet();
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            executor.shutdown();
            boolean completed = executor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(completed).isTrue();

            // Exactly one should succeed
            assertThat(successCount.get()).isEqualTo(1);
            assertThat(failureCount.get()).isEqualTo(1);

            // Verify only one user_event exists for participant in the overlapping range
            List<UserEvent> events = userEventRepository.findOverlappingEvents(participant.getId(), meeting1Start, meeting2End);
            assertThat(events).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * Test: Delete FREE slot that overlaps with existing user_event.
     * Expected: Deletion fails with ConflictException ("meeting wins" rule).
     */
    @Test
    void testDeleteFreeSlotWithOverlappingEvent() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));

        Instant meetingStart = Instant.parse("2026-02-20T10:00:00Z");
        Instant meetingEnd = Instant.parse("2026-02-20T11:00:00Z");

        // Create and book a meeting
        TimeSlot orgSlot = timeSlotService.createSlot(organizer.getId(), meetingStart, meetingEnd, TimeSlotStatus.FREE);
        TimeSlot participantSlot = timeSlotService.createSlot(participant.getId(), meetingStart.minusSeconds(1800), meetingEnd.plusSeconds(1800), TimeSlotStatus.FREE);

        MeetingRequest request = new MeetingRequest(
                organizer.getId(),
                orgSlot.getId(),
                "Test Meeting",
                null,
                List.of(participant.getId())
        );
        meetingService.bookMeeting(request);

        // Verify user_event was created
        List<UserEvent> events = userEventRepository.findOverlappingEvents(participant.getId(), meetingStart, meetingEnd);
        assertThat(events).isNotEmpty();

        // Attempt to delete the participant's FREE slot that overlaps the user_event
        assertThatThrownBy(() -> timeSlotService.deleteSlot(participant.getId(), participantSlot.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Overlaps with existing user event");
    }

    /**
     * Test: Update FREE slot to BUSY while it overlaps with existing user_event.
     * Expected: Update fails with ConflictException ("meetings win" rule).
     */
    @Test
    void testUpdateSlotToBusyWhileOverlappingEvent() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));

        Instant meetingStart = Instant.parse("2026-02-20T10:00:00Z");
        Instant meetingEnd = Instant.parse("2026-02-20T11:00:00Z");

        // Create and book a meeting
        TimeSlot orgSlot = timeSlotService.createSlot(organizer.getId(), meetingStart, meetingEnd, TimeSlotStatus.FREE);
        TimeSlot participantSlot = timeSlotService.createSlot(participant.getId(), meetingStart.minusSeconds(1800), meetingEnd.plusSeconds(1800), TimeSlotStatus.FREE);

        MeetingRequest request = new MeetingRequest(
                organizer.getId(),
                orgSlot.getId(),
                "Test Meeting",
                null,
                List.of(participant.getId())
        );
        meetingService.bookMeeting(request);

        // Attempt to change the slot to BUSY (which overlaps the user_event)
        assertThatThrownBy(() -> timeSlotService.updateSlot(participant.getId(), participantSlot.getId(),
                Optional.empty(), Optional.empty(), Optional.of(TimeSlotStatus.BUSY)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Overlaps with existing user event");
    }

    /**
     * Test: Update FREE slot to shrink coverage, removing overlap with user_event.
     * Expected: Update fails with ConflictException ("meeting wins" rule).
     */
    @Test
    void testUpdateSlotShrinkRemovingEventCoverage() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));

        Instant meetingStart = Instant.parse("2026-02-20T10:00:00Z");
        Instant meetingEnd = Instant.parse("2026-02-20T11:00:00Z");

        // Create and book a meeting
        TimeSlot orgSlot = timeSlotService.createSlot(organizer.getId(), meetingStart, meetingEnd, TimeSlotStatus.FREE);
        TimeSlot participantSlot = timeSlotService.createSlot(participant.getId(), meetingStart.minusSeconds(1800), meetingEnd.plusSeconds(1800), TimeSlotStatus.FREE);

        MeetingRequest request = new MeetingRequest(
                organizer.getId(),
                orgSlot.getId(),
                "Test Meeting",
                null,
                List.of(participant.getId())
        );
        meetingService.bookMeeting(request);

        // Try to shrink slot to [09:30, 10:00), which removes coverage of the meeting [10:00, 11:00)
        Instant newEnd = Instant.parse("2026-02-20T10:00:00Z");
        assertThatThrownBy(() -> timeSlotService.updateSlot(participant.getId(), participantSlot.getId(),
                Optional.empty(), Optional.of(newEnd), Optional.empty()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Overlaps with existing user event");
    }
}
