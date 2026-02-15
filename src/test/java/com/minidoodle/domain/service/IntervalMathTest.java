package com.minidoodle.domain.service;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IntervalMathTest {

    @Test
    void mergeBusyIntervalsCombinesOverlaps() {
        List<IntervalWindow> input = List.of(
                new IntervalWindow(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T10:30:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );

        List<IntervalWindow> merged = IntervalMath.mergeBusyIntervals(input);

        assertThat(merged).containsExactly(
                new IntervalWindow(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );
    }

    @Test
    void subtractBusyFromFreeSplitsIntervals() {
        List<IntervalWindow> free = List.of(
                new IntervalWindow(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
        List<IntervalWindow> busy = List.of(
                new IntervalWindow(Instant.parse("2026-02-15T09:30:00Z"), Instant.parse("2026-02-15T10:00:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T11:00:00Z"), Instant.parse("2026-02-15T11:30:00Z"))
        );

        List<IntervalWindow> result = IntervalMath.subtractBusyFromFree(free, busy);

        assertThat(result).containsExactly(
                new IntervalWindow(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T09:30:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new IntervalWindow(Instant.parse("2026-02-15T11:30:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
    }
}

