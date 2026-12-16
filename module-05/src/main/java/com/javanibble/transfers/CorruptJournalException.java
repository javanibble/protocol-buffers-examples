package com.javanibble.transfers;

/** Thrown when a journal entry cannot be parsed. {@link #validEntries()} says how many entries came before it. */
public final class CorruptJournalException extends RuntimeException {

    private final int validEntries;

    public CorruptJournalException(int validEntries, Throwable cause) {
        super("journal is corrupt after " + validEntries + " valid entries", cause);
        this.validEntries = validEntries;
    }

    public int validEntries() {
        return validEntries;
    }
}
