package com.minidoodle.integration;

import com.minidoodle.domain.model.Meeting;
import com.minidoodle.domain.model.TimeSlot;
import com.minidoodle.domain.model.TimeSlotStatus;
import com.minidoodle.domain.model.User;
import com.minidoodle.domain.repository.MeetingRepository;
import com.minidoodle.domain.repository.TimeSlotRepository;
import com.minidoodle.domain.repository.UserEventRepository;
import com.minidoodle.domain.repository.UserRepository;
import com.minidoodle.testsupport.AbstractPostgresIntegrationTest;
import com.minidoodle.testsupport.booking.BookingRequest;
import com.minidoodle.testsupport.booking.BookingService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(BookingIntegrationTest.StubBookingConfig.class)
class BookingIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private UserEventRepository userEventRepository;

    @Test
    void bookingHappyPathCreatesMeetingAndUserEvents() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), "organizer@example.com", "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), "participant@example.com", "Participant"));
        Instant start = Instant.parse("2026-02-15T10:00:00Z");
        Instant end = Instant.parse("2026-02-15T11:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        BookingRequest request = new BookingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Planning",
                "Discuss roadmap",
                List.of(participant.getId())
        );

        UUID meetingId = bookingService.bookMeeting(request);

        Optional<Meeting> meeting = meetingRepository.findById(meetingId);
        assertThat(meeting).isPresent();
        assertThat(userEventRepository.findByMeetingId(meetingId)).hasSize(2);

        TimeSlot updatedSlot = timeSlotRepository.findById(organizerSlot.getId()).orElseThrow();
        assertThat(updatedSlot.getStatus()).isEqualTo(TimeSlotStatus.BUSY);
        assertThat(updatedSlot.getMeetingId()).isEqualTo(meetingId);
    }

    @Test
    void bookingFailsWhenParticipantLacksFreeCoverage() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), "organizer2@example.com", "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), "participant2@example.com", "Participant"));
        Instant start = Instant.parse("2026-02-15T12:00:00Z");
        Instant end = Instant.parse("2026-02-15T13:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);

        BookingRequest request = new BookingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "Coverage",
                null,
                List.of(participant.getId())
        );

        assertThatThrownBy(() -> bookingService.bookMeeting(request))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void bookingFailsWhenParticipantHasConflict() {
        User organizer = userRepository.save(new User(UUID.randomUUID(), "organizer3@example.com", "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), "participant3@example.com", "Participant"));
        Instant start = Instant.parse("2026-02-15T14:00:00Z");
        Instant end = Instant.parse("2026-02-15T15:00:00Z");

        TimeSlot organizerSlot = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        BookingRequest first = new BookingRequest(
                organizer.getId(),
                organizerSlot.getId(),
                "First",
                null,
                List.of(participant.getId())
        );
        bookingService.bookMeeting(first);

        TimeSlot organizerSlot2 = createSlot(organizer, start.plusSeconds(900), end.plusSeconds(900), TimeSlotStatus.FREE);
        BookingRequest second = new BookingRequest(
                organizer.getId(),
                organizerSlot2.getId(),
                "Second",
                null,
                List.of(participant.getId())
        );

        assertThatThrownBy(() -> bookingService.bookMeeting(second))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void concurrentBookingOverlapsAllowOnlyOneSuccess() throws Exception {
        User organizer = userRepository.save(new User(UUID.randomUUID(), "organizer4@example.com", "Organizer"));
        User participant = userRepository.save(new User(UUID.randomUUID(), "participant4@example.com", "Participant"));
        Instant start = Instant.parse("2026-02-15T16:00:00Z");
        Instant end = Instant.parse("2026-02-15T17:00:00Z");

        TimeSlot organizerSlot1 = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        TimeSlot organizerSlot2 = createSlot(organizer, start, end, TimeSlotStatus.FREE);
        createSlot(participant, start, end, TimeSlotStatus.FREE);

        BookingRequest request1 = new BookingRequest(
                organizer.getId(),
                organizerSlot1.getId(),
                "Concurrent 1",
                null,
                List.of(participant.getId())
        );
        BookingRequest request2 = new BookingRequest(
                organizer.getId(),
                organizerSlot2.getId(),
                "Concurrent 2",
                null,
                List.of(participant.getId())
        );

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);

        Future<?> first = executor.submit(() -> {
            awaitLatch(latch);
            bookingService.bookMeeting(request1);
        });
        Future<?> second = executor.submit(() -> {
            awaitLatch(latch);
            bookingService.bookMeeting(request2);
        });

        latch.countDown();

        assertThatThrownBy(() -> first.get())
                .isInstanceOf(Exception.class);
        assertThatThrownBy(() -> second.get())
                .isInstanceOf(Exception.class);

        executor.shutdownNow();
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

    @TestConfiguration
    static class StubBookingConfig {

        @Bean
        BookingService bookingService() {
            return request -> {
                throw new UnsupportedOperationException("Booking not implemented");
            };
        }
    }
}

