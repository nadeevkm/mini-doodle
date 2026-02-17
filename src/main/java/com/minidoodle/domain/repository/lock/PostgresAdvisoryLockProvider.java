package com.minidoodle.domain.repository.lock;

import io.micrometer.core.annotation.Timed;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
public class PostgresAdvisoryLockProvider implements LockProvider {

    private static final long SECONDS_PER_HOUR = 3600L;
    private final JdbcTemplate jdbcTemplate;

    public PostgresAdvisoryLockProvider(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Timed(value = "lock.acquire.duration", description = "Time spent acquiring advisory locks")
    public void lockUsersHourBuckets(Set<UUID> userIds, Instant start, Instant endExclusive) {
        int firstHour = epochHour(start.truncatedTo(ChronoUnit.HOURS));
        int lastHour  = epochHour(endExclusive.minusNanos(1).truncatedTo(ChronoUnit.HOURS));

        List<Key> keys = new ArrayList<>();
        for (UUID userId : userIds) {
            int userKey = userId.hashCode();
            for (int h = firstHour; h <= lastHour; h++) {
                keys.add(new Key(userKey, h));
            }
        }

        keys.sort(Comparator.comparingInt(Key::k1).thenComparingInt(Key::k2));

        for (Key k : keys) {
            jdbcTemplate.query(
                    "select pg_advisory_xact_lock(?, ?)",
                    rs -> null,
                    k.k1, k.k2
            );
        }
    }

    private static int epochHour(Instant hourTruncated) {
        return (int) Math.floorDiv(hourTruncated.getEpochSecond(), SECONDS_PER_HOUR);
    }

    private record Key(int k1, int k2) { }
}
