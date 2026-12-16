package com.javanibble.module_04.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock that stands still until a test moves it, so audit timestamps are exact and repeatable. */
public final class TestClock extends Clock {

    /** 1 March 2026, 09:00 UTC: where every {@link #start()} clock begins. */
    public static final Instant START = Instant.parse("2026-03-01T09:00:00Z");

    private Instant now;

    private TestClock(Instant now) {
        this.now = now;
    }

    /** A clock at {@link #START}. */
    public static TestClock start() {
        return new TestClock(START);
    }

    /** Moves the clock forward. */
    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException("TestClock is always UTC");
    }
}
