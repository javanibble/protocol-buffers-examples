package com.javanibble.events;

import java.util.List;

/** Thrown when an incoming event breaks one or more rules; it lists every violation, not only the first (Module 10.1). */
public final class InvalidEventException extends RuntimeException {

    private final List<String> violations;

    public InvalidEventException(List<String> violations) {
        super("invalid event: " + String.join("; ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
