package com.minidoodle.integration;

import com.minidoodle.api.dto.MeetingRequest;
import com.minidoodle.api.dto.TimeSlotStatus;
import com.minidoodle.domain.exceptions.ConflictException;
import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.domain.service.MeetingService;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MeetingService meetingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private UserEventRepository userEventRepository;

    @Test
    void bookingHappyPathCreatesMeetingAndUserEvents() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));
        Instant start = Instant.parse("2026-02-15T10:00:00Z");
        Instant end = Instant.parse("2026-02-15T11:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        MeetingRequest request = new MeetingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Planning",
                "Discuss roadmap",
                List.of(participant.getId())
        );

        Meeting meeting = meetingService.bookMeeting(request);
        UUID meetingId = meeting.getId();

        assertThat(userEventRepository.findByMeetingId(meetingId)).hasSize(2);

        TimeSlot updatedSlot = timeSlotRepository.findById(organizerSlot.getId()).orElseThrow();
        assertThat(updatedSlot.getStatus()).isEqualTo(TimeSlotStatus.BUSY);
        assertThat(updatedSlot.getMeetingId()).isEqualTo(meetingId);
    }

    @Test
    void bookingFailsWhenParticipantLacksFreeCoverage() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));
        Instant start = Instant.parse("2026-02-15T12:00:00Z");
        Instant end = Instant.parse("2026-02-15T13:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);

        MeetingRequest request = new MeetingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Coverage",
                null,
                List.of(participant.getId())
        );

        assertThatThrownBy(() -> meetingService.bookMeeting(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void bookingFailsWhenParticipantHasConflict() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User alternateOrganizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer Two"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));
        Instant start = Instant.parse("2026-02-15T14:00:00Z");
        Instant end = Instant.parse("2026-02-15T15:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        MeetingRequest first = new MeetingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "First",
                null,
                List.of(participant.getId())
        );
        meetingService.bookMeeting(first);

        TimeSlot organizerSlot2 = createSlot(alternateOrganizer, start.plusSeconds(900), end.plusSeconds(900), TimeSlotStatus.FREE);
        MeetingRequest second = new MeetingRequest(
                alternateOrganizer.getId(),
                organizerSlot2.getId(),
                "Second",
                null,
                List.of(participant.getId())
        );

        assertThatThrownBy(() -> meetingService.bookMeeting(second))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void concurrentBookingOverlapsAllowOnlyOneSuccess() throws Exception {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User alternateOrganizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer Two"));
        User participant = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant"));
        Instant start = Instant.parse("2026-02-15T16:00:00Z");
        Instant end = Instant.parse("2026-02-15T17:00:00Z");

        TimeSlot organizerSlot1 = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        TimeSlot organizerSlot2 = createSlot(alternateOrganizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        MeetingRequest request1 = new MeetingRequest(
                organizer.getId(),
                organizerSlot1.getId(),
                "Concurrent 1",
                null,
                List.of(participant.getId())
        );
        MeetingRequest request2 = new MeetingRequest(
                alternateOrganizer.getId(),
                organizerSlot2.getId(),
                "Concurrent 2",
                null,
                List.of(participant.getId())
        );

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        Future<?> first = executor.submit(() -> {
            awaitLatch(latch);
            try {
                meetingService.bookMeeting(request1);
                successCount.incrementAndGet();
            } catch (ConflictException ex) {
                conflictCount.incrementAndGet();
            }
        });
        Future<?> second = executor.submit(() -> {
            awaitLatch(latch);
            try {
                meetingService.bookMeeting(request2);
                successCount.incrementAndGet();
            } catch (ConflictException ex) {
                conflictCount.incrementAndGet();
            }
        });

        latch.countDown();
        first.get();
        second.get();
        executor.shutdownNow();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(1);
    }

    @Test
    void concurrentBookingSameOrganizerSlotAllowsOnlyOneSuccess() throws Exception {
        User organizer = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("organizer"), "Organizer"));
        User participant1 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant One"));
        User participant2 = userRepository.save(new User(UUID.randomUUID(), uniqueEmail("participant"), "Participant Two"));

        Instant start = Instant.parse("2026-02-15T18:00:00Z");
        Instant end = Instant.parse("2026-02-15T19:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant1, start, end, TimeSlotStatus.FREE);
        createSlot(participant2, start, end, TimeSlotStatus.FREE);

        MeetingRequest request1 = new MeetingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Same slot 1",
                null,
                List.of(participant1.getId())
        );
        MeetingRequest request2 = new MeetingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Same slot 2",
                null,
                List.of(participant2.getId())
        );

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger busyCount = new AtomicInteger(0);

        Future<?> first = executor.submit(() -> {
            awaitLatch(latch);
            try {
                meetingService.bookMeeting(request1);
                successCount.incrementAndGet();
            } catch (ConflictException ex) {
                if (ex.getMessage() != null && ex.getMessage().contains("Organizer slot is not available")) {
                    busyCount.incrementAndGet();
                } else {
                    throw ex;
                }
            }
        });
        Future<?> second = executor.submit(() -> {
            awaitLatch(latch);
            try {
                meetingService.bookMeeting(request2);
                successCount.incrementAndGet();
            } catch (ConflictException ex) {
                if (ex.getMessage() != null && ex.getMessage().contains("Organizer slot is not available")) {
                    busyCount.incrementAndGet();
                } else {
                    throw ex;
                }
            }
        });

        latch.countDown();
        first.get();
        second.get();
        executor.shutdownNow();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(busyCount.get()).isEqualTo(1);

        TimeSlot updatedSlot = timeSlotRepository.findById(organizerSlot.getId()).orElseThrow();
        assertThat(updatedSlot.getStatus()).isEqualTo(TimeSlotStatus.BUSY);
        assertThat(updatedSlot.getMeetingId()).isNotNull();
    }

    private void awaitLatch(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private TimeSlot createSlot(User user, Instant start, Instant end, TimeSlotStatus status) {
        TimeSlot slot = new TimeSlot(UUID.randomUUID(), user, start, end, status, null);
        return timeSlotRepository.saveAndFlush(slot);
    }
}
