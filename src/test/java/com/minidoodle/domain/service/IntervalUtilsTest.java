package com.minidoodle.domain.service;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IntervalUtilsTest {

    @Test
    void mergeBusyIntervalsCombinesOverlaps() {
        List<Interval> input = List.of(
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new Interval(Instant.parse("2026-02-15T10:30:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new Interval(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );

        List<Interval> merged = IntervalUtils.mergeBusyIntervals(input);

        assertThat(merged).containsExactly(
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new Interval(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );
    }

    @Test
    void subtractBusyFromFreeSplitsIntervals() {
        List<Interval> free = List.of(
                new Interval(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
        List<Interval> busy = List.of(
                new Interval(Instant.parse("2026-02-15T09:30:00Z"), Instant.parse("2026-02-15T10:00:00Z")),
                new Interval(Instant.parse("2026-02-15T11:00:00Z"), Instant.parse("2026-02-15T11:30:00Z"))
        );

        List<Interval> result = IntervalUtils.subtractBusyFromFree(free, busy);

        assertThat(result).containsExactly(
                new Interval(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T09:30:00Z")),
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new Interval(Instant.parse("2026-02-15T11:30:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
    }
}

