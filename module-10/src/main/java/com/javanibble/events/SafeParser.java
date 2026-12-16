package com.javanibble.events;

import java.io.InputStream;
import java.util.Objects;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;

/**
 * Parses untrusted bytes with tighter limits than protobuf's defaults (Module 10.3).
 * <p>
 * {@code CodedInputStream} has both limits, but with a trap: {@code setSizeLimit} only counts bytes read from a stream.
 * Over a byte array it does nothing, so for arrays the parser checks the length itself before it parses.
 */
public final class SafeParser {

    private SafeParser() {
    }

    public static <T extends Message> T parse(byte[] bytes, Parser<T> parser, ParseLimits limits)
            throws InvalidProtocolBufferException {
        Objects.requireNonNull(bytes, "bytes");
        if (bytes.length > limits.maxBytes()) {
            throw new InvalidProtocolBufferException(
                    "message of " + bytes.length + " bytes is over the limit of " + limits.maxBytes());
        }
        CodedInputStream input = CodedInputStream.newInstance(bytes);
        input.setRecursionLimit(limits.maxDepth());
        return parser.parseFrom(input);
    }

    public static <T extends Message> T parse(InputStream in, Parser<T> parser, ParseLimits limits)
            throws InvalidProtocolBufferException {
        CodedInputStream input = CodedInputStream.newInstance(Objects.requireNonNull(in, "in"));
        input.setSizeLimit(limits.maxBytes());
        input.setRecursionLimit(limits.maxDepth());
        return parser.parseFrom(input);
    }
}
