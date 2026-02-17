package com.minidoodle.domain.repository.lock;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public interface LockProvider {
    void lockUsersHourBuckets(Set<UUID> userIds, Instant start, Instant endExclusive);

    default void lockUserHourBuckets(UUID userId, Instant start, Instant endExclusive) {
        lockUsersHourBuckets(Set.of(userId), start, endExclusive);
    }
}
