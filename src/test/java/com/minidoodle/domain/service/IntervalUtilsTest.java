package com.minidoodle.domain.service;

import java.time.Instant;
import java.util.List;

import com.minidoodle.domain.model.Interval;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class IntervalUtilsTest {

    @Test
    void mergeOverlappingCombinesOverlaps() {
        List<Interval> input = List.of(
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new Interval(Instant.parse("2026-02-15T10:30:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new Interval(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );

        List<Interval> merged = IntervalUtils.mergeOverlapping(input);

        assertThat(merged).containsExactly(
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:30:00Z")),
                new Interval(Instant.parse("2026-02-15T12:00:00Z"), Instant.parse("2026-02-15T12:30:00Z"))
        );
    }

    @Test
    void subtractSplitsIntervals() {
        List<Interval> toSubtractFrom = List.of(
                new Interval(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
        List<Interval> toSubtract = List.of(
                new Interval(Instant.parse("2026-02-15T09:30:00Z"), Instant.parse("2026-02-15T10:00:00Z")),
                new Interval(Instant.parse("2026-02-15T11:00:00Z"), Instant.parse("2026-02-15T11:30:00Z"))
        );

        List<Interval> result = IntervalUtils.subtract(toSubtractFrom, toSubtract);

        assertThat(result).containsExactly(
                new Interval(Instant.parse("2026-02-15T09:00:00Z"), Instant.parse("2026-02-15T09:30:00Z")),
                new Interval(Instant.parse("2026-02-15T10:00:00Z"), Instant.parse("2026-02-15T11:00:00Z")),
                new Interval(Instant.parse("2026-02-15T11:30:00Z"), Instant.parse("2026-02-15T12:00:00Z"))
        );
    }

    @Test
    void testOverlaps() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:30:00Z");
        Instant t3 = Instant.parse("2026-02-20T11:30:00Z");

        Interval a = new Interval(t0, t1);
        Interval b = new Interval(t2, t3);

        // [10:00, 11:00) and [10:30, 11:30) overlap
        assertThat(IntervalUtils.overlaps(a, b)).isTrue();
        assertThat(IntervalUtils.overlaps(b, a)).isTrue();
    }

    @Test
    void testNoOverlapDisjoint() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T12:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T13:00:00Z");

        Interval a = new Interval(t0, t1);
        Interval b = new Interval(t2, t3);

        // [10:00, 11:00) and [12:00, 13:00) don't overlap
        assertThat(IntervalUtils.overlaps(a, b)).isFalse();
        assertThat(IntervalUtils.overlaps(b, a)).isFalse();
    }

    @Test
    void testNoOverlapAdjacent() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T12:00:00Z");

        Interval a = new Interval(t0, t1);
        Interval b = new Interval(t2, t3);

        // [10:00, 11:00) and [11:00, 12:00) are adjacent (don't overlap in half-open semantics)
        assertThat(IntervalUtils.overlaps(a, b)).isFalse();
        assertThat(IntervalUtils.overlaps(b, a)).isFalse();
    }

    @Test
    void testIsContainedIn() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:30:00Z");
        Instant t3 = Instant.parse("2026-02-20T10:45:00Z");

        Interval small = new Interval(t2, t3);
        Interval large = new Interval(t0, t1);

        assertThat(IntervalUtils.isContainedIn(small, large)).isTrue();
        assertThat(IntervalUtils.isContainedIn(large, small)).isFalse();
        assertThat(IntervalUtils.isContainedIn(large, large)).isTrue();
    }

    @Test
    void testAnyOverlaps() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T12:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T13:00:00Z");
        Instant t4 = Instant.parse("2026-02-20T10:30:00Z");
        Instant t5 = Instant.parse("2026-02-20T11:30:00Z");

        Interval target = new Interval(t4, t5);
        List<Interval> intervals = List.of(
                new Interval(t0, t1),  // [10:00, 11:00) overlaps [10:30, 11:30)
                new Interval(t2, t3)   // [12:00, 13:00) doesn't overlap
        );

        assertThat(IntervalUtils.anyOverlaps(intervals, target)).isTrue();
    }

    @Test
    void testAnyOverlapsNone() {
        Instant t0 = Instant.parse("2026-02-20T12:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T13:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T14:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T15:00:00Z");
        Instant t4 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t5 = Instant.parse("2026-02-20T11:00:00Z");

        Interval target = new Interval(t4, t5);
        List<Interval> intervals = List.of(
                new Interval(t0, t1),  // [12:00, 13:00) doesn't overlap [10:00, 11:00)
                new Interval(t2, t3)   // [14:00, 15:00) doesn't overlap
        );

        assertThat(IntervalUtils.anyOverlaps(intervals, target)).isFalse();
    }

    @Test
    void testCalculateRemovedFullOverlap() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t0, t1);

        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).isEmpty();
    }

    @Test
    void testCalculateRemovedNoOverlap() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T12:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T13:00:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t2, t3);

        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).containsExactly(old);
    }

    @Test
    void testCalculateRemovedLeftShrink() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:30:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t2, t1);

        // old = [10:00, 11:00), new = [10:30, 11:00)
        // removed = [10:00, 10:30)
        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).containsExactly(new Interval(t0, t2));
    }

    @Test
    void testCalculateRemovedRightShrink() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:30:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t0, t2);

        // old = [10:00, 11:00), new = [10:00, 10:30)
        // removed = [10:30, 11:00)
        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).containsExactly(new Interval(t2, t1));
    }

    @Test
    void testCalculateRemovedBothSides() {
        Instant t0 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t1 = Instant.parse("2026-02-20T12:00:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:30:00Z");
        Instant t3 = Instant.parse("2026-02-20T11:30:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t2, t3);

        // old = [10:00, 12:00), new = [10:30, 11:30)
        // removed = [10:00, 10:30) and [11:30, 12:00)
        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).containsExactly(
                new Interval(t0, t2),
                new Interval(t3, t1)
        );
    }

    @Test
    void testCalculateRemovedNewContainsOld() {
        Instant t0 = Instant.parse("2026-02-20T10:30:00Z");
        Instant t1 = Instant.parse("2026-02-20T11:30:00Z");
        Instant t2 = Instant.parse("2026-02-20T10:00:00Z");
        Instant t3 = Instant.parse("2026-02-20T12:00:00Z");

        Interval old = new Interval(t0, t1);
        Interval new_ = new Interval(t2, t3);

        // old = [10:30, 11:30), new = [10:00, 12:00)
        // new fully contains old, nothing removed
        List<Interval> removed = IntervalUtils.calculateRemoved(old, new_);
        assertThat(removed).isEmpty();
    }
}

