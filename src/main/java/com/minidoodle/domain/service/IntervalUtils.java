package com.minidoodle.domain.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class IntervalUtils {

    private IntervalUtils() {
    }

    public static List<Interval> mergeBusyIntervals(List<Interval> intervals) {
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

    public static List<Interval> subtractBusyFromFree(
            List<Interval> freeIntervals,
            List<Interval> busyIntervals
    ) {
        if (freeIntervals == null || freeIntervals.isEmpty()) {
            return List.of();
        }

        List<Interval> mergedBusy = mergeBusyIntervals(busyIntervals);
        List<Interval> result = new ArrayList<>();

        for (Interval free : freeIntervals) {
            Interval cursor = free;
            for (Interval busy : mergedBusy) {
                if (!busy.end().isAfter(cursor.start()) || !busy.start().isBefore(cursor.end())) {
                    continue;
                }

                if (busy.start().isAfter(cursor.start())) {
                    result.add(new Interval(cursor.start(), busy.start()));
                }

                if (busy.end().isBefore(cursor.end())) {
                    cursor = new Interval(busy.end(), cursor.end());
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
