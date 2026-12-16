package com.javanibble.audit;

import java.time.Instant;
import java.util.Objects;

import com.google.protobuf.Duration;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Timestamps;

/**
 * Converts between {@code java.time} and the protobuf {@link Timestamp} and {@link Duration} messages.
 * <p>
 * Both protobuf types are plain messages of {@code seconds} + {@code nanos}, so any combination can be built, including
 * invalid ones (nanos above 999,999,999, a year after 9999). These conversions check validity with
 * {@code Timestamps.checkValid} and {@code Durations.checkValid} from protobuf-java-util, so a bad value fails at the
 * edge instead of deep inside the code (Module 4.1, 4.2).
 */
public final class TimeConversions {

    private TimeConversions() {
    }

    public static Timestamp toTimestamp(Instant instant) {
        Objects.requireNonNull(instant, "instant");
        return Timestamps.checkValid(Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build());
    }

    public static Instant toInstant(Timestamp timestamp) {
        Timestamps.checkValid(timestamp);
        return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }

    public static Duration toProtoDuration(java.time.Duration duration) {
        Objects.requireNonNull(duration, "duration");
        long seconds = duration.getSeconds();
        int nanos = duration.getNano();
        if (seconds < 0 && nanos > 0) {
            // java.time keeps nanos positive: -1.5s is -2s + 500,000,000ns.
            // protobuf wants nanos with the sign of seconds: -1.5s is -1s - 500,000,000ns.
            seconds += 1;
            nanos -= 1_000_000_000;
        }
        return Durations.checkValid(Duration.newBuilder().setSeconds(seconds).setNanos(nanos).build());
    }

    public static java.time.Duration toJavaDuration(Duration duration) {
        Durations.checkValid(duration);
        return java.time.Duration.ofSeconds(duration.getSeconds(), duration.getNanos());
    }
}
