package com.javanibble.events;

/**
 * How much untrusted input {@link SafeParser} accepts (Module 10.3).
 *
 * @param maxBytes the largest message, in bytes
 * @param maxDepth how many levels of nested messages, below the outermost one
 */
public record ParseLimits(int maxBytes, int maxDepth) {

    /** 1 MiB and 32 levels: far below protobuf's own limits of 2 GiB and 100 levels. */
    public static final ParseLimits DEFAULTS = new ParseLimits(1 << 20, 32);

    public ParseLimits {
        if (maxBytes <= 0 || maxDepth <= 0) {
            throw new IllegalArgumentException("limits must be positive: " + maxBytes + ", " + maxDepth);
        }
    }
}
