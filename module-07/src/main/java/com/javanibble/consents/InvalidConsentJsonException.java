package com.javanibble.consents;

/** Thrown when consent JSON cannot be parsed. The message is protobuf's own, so it names the field at fault. */
public final class InvalidConsentJsonException extends RuntimeException {

    public InvalidConsentJsonException(String message, Throwable cause) {
        super(message, cause);
    }
}
