package com.javanibble.ledger;

import java.util.List;

/** Thrown when ledger bytes parse, but required fields are missing (Module 9.1 and 9.5). */
public final class IncompleteEntryException extends RuntimeException {

    private final List<String> missingFields;

    public IncompleteEntryException(List<String> missingFields) {
        super("ledger entry is missing required fields " + missingFields);
        this.missingFields = List.copyOf(missingFields);
    }

    public List<String> missingFields() {
        return missingFields;
    }
}
