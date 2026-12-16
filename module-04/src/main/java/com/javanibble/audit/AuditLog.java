package com.javanibble.audit;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.Any;
import com.google.protobuf.Duration;
import com.google.protobuf.Message;
import com.google.protobuf.Struct;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import com.google.protobuf.util.Values;

import com.javanibble.audit.v1.AuditEvent;

/**
 * An append-only, in-memory audit log.
 * <p>
 * The log takes a {@link Clock}, so tests decide what "now" is and can assert exact timestamps (Module 4.1). Each
 * event packs its detail message into an {@code Any} (Module 4.3) and its context map into a {@code Struct}
 * (Module 4.4). Queries compare timestamps with {@code Timestamps.comparator()}, since a {@code Timestamp} message is
 * not {@link Comparable}.
 */
public final class AuditLog {

    private final Clock clock;
    private final List<AuditEvent> events = new ArrayList<>();

    public AuditLog(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Records an event at the clock's current instant. The context values may be strings, numbers, booleans or
     * {@code null}; anything else is rejected.
     */
    public AuditEvent record(String actor, String action, Duration latency, Message detail, Map<String, ?> context) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(detail, "detail");
        if (action.isBlank()) {
            throw new IllegalArgumentException("action must not be blank");
        }
        AuditEvent event = AuditEvent.newBuilder()
                .setEventId("evt-" + (events.size() + 1))
                .setOccurredAt(TimeConversions.toTimestamp(clock.instant()))
                .setActor(actor)
                .setAction(action)
                .setLatency(latency)
                .setDetail(Any.pack(detail))
                .setContext(toStruct(context))
                .build();
        events.add(event);
        return event;
    }

    public List<AuditEvent> events() {
        return List.copyOf(events);
    }

    /** Events with {@code from <= occurred_at < to}. */
    public List<AuditEvent> between(Instant from, Instant to) {
        Timestamp start = TimeConversions.toTimestamp(from);
        Timestamp end = TimeConversions.toTimestamp(to);
        return events.stream()
                .filter(e -> Timestamps.compare(e.getOccurredAt(), start) >= 0)
                .filter(e -> Timestamps.compare(e.getOccurredAt(), end) < 0)
                .toList();
    }

    private static Struct toStruct(Map<String, ?> context) {
        Struct.Builder struct = Struct.newBuilder();
        context.forEach((key, value) -> struct.putFields(key, switch (value) {
            case null -> Values.ofNull();
            case String s -> Values.of(s);
            case Boolean b -> Values.of(b);
            case Number n -> Values.of(n.doubleValue());    // a Struct number is always a double
            default -> throw new IllegalArgumentException(
                    "context value for " + key + " is a " + value.getClass().getSimpleName());
        }));
        return struct.build();
    }
}
