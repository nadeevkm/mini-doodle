package com.minidoodle.domain.service;

import com.minidoodle.domain.model.Interval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class IntervalUtils {

    private IntervalUtils() {
    }

    public static boolean overlaps(Interval a, Interval b) {
        return a.start().isBefore(b.end()) && a.end().isAfter(b.start());
    }

    public static boolean isContainedIn(Interval a, Interval b) {
        return !a.start().isBefore(b.start()) && !a.end().isAfter(b.end());
    }

    public static boolean anyOverlaps(List<Interval> intervals, Interval target) {
        return intervals.stream().anyMatch(iv -> overlaps(iv, target));
    }

    /**
     * Calculate the portion of 'old' interval that is NOT in 'new' interval.
     * Returns list of intervals representing the removed/uncovered portions.
     * Uses half-open semantics [start, end).
     *
     * Examples:
     * - old=[10:00, 11:00), new=[10:00, 11:00) → removed=[]
     * - old=[10:00, 11:00), new=[10:30, 11:00) → removed=[[10:00, 10:30))
     * - old=[10:00, 11:00), new=[10:00, 10:30) → removed=[[10:30, 11:00))
     * - old=[10:00, 12:00), new=[10:30, 11:00) → removed=[[10:00, 10:30), [11:00, 12:00))
     */
    public static List<Interval> calculateRemoved(Interval oldOne, Interval newOne) {
        List<Interval> removed = new ArrayList<>();

        if (isContainedIn(oldOne, newOne)) {
            return removed;
        }

        if (!overlaps(oldOne, newOne)) {
            removed.add(oldOne);
            return removed;
        }

        if (oldOne.start().isBefore(newOne.start())) {
            removed.add(new Interval(oldOne.start(), newOne.start()));
        }

        if (newOne.end().isBefore(oldOne.end())) {
            removed.add(new Interval(newOne.end(), oldOne.end()));
        }

        return removed;
    }

    public static List<Interval> mergeOverlapping(List<Interval> intervals) {
        if (intervals == null || intervals.isEmpty()) {
            return List.of();
        }

        List<Interval> sorted = new ArrayList<>(intervals);
        sorted.sort(Comparator.comparing(Interval::start));

        List<Interval> merged = new ArrayList<>();
        Interval current = sorted.get(0);

        for (int i = 1; i < sorted.size(); i++) {
            Interval next = sorted.get(i);
            if (!next.start().isAfter(current.end())) {
                current = new Interval(current.start(), maxInstant(current.end(), next.end()));
            } else {
                merged.add(current);
                current = next;
            }
        }

        merged.add(current);
        return merged;
    }

    public static List<Interval> subtract(
            List<Interval> toSubtractFrom,
            List<Interval> toSubtract
    ) {
        if (toSubtractFrom == null || toSubtractFrom.isEmpty()) {
            return List.of();
        }

        List<Interval> mergedToSubtract = mergeOverlapping(toSubtract);
        List<Interval> result = new ArrayList<>();

        for (Interval interval : toSubtractFrom) {
            Interval cursor = interval;
            for (Interval subtract : mergedToSubtract) {
                if (!subtract.end().isAfter(cursor.start()) || !subtract.start().isBefore(cursor.end())) {
                    continue;
                }

                if (subtract.start().isAfter(cursor.start())) {
                    result.add(new Interval(cursor.start(), subtract.start()));
                }

                if (subtract.end().isBefore(cursor.end())) {
                    cursor = new Interval(subtract.end(), cursor.end());
                } else {
                    cursor = null;
                    break;
                }
            }

            if (cursor != null && cursor.start().isBefore(cursor.end())) {
                result.add(cursor);
            }
        }

        result.sort(Comparator.comparing(Interval::start));
        return result;
    }

    private static java.time.Instant maxInstant(java.time.Instant left, java.time.Instant right) {
        return left.isAfter(right) ? left : right;
    }
}
