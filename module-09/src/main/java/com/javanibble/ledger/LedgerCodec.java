package com.javanibble.ledger;

import java.util.Objects;
import java.util.Optional;

import com.google.protobuf.ExtensionRegistry;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;

import com.javanibble.ledger.proto2.LedgerEntry;
import com.javanibble.ledger.proto2.RegulatoryProto;

/**
 * Reads ledger entries from the core-banking system, which still writes proto2.
 * <p>
 * Two proto2 details shape it. Required fields are checked by the parser, but the codec parses partially first, so it
 * can say which fields are missing instead of failing with one message (Module 9.1). Extensions are only read when the
 * parser has an {@link ExtensionRegistry} that knows them, so the codec carries one with every regulatory extension
 * (Module 9.2). The same parse serves the migration to Editions (Module 9.5).
 */
public final class LedgerCodec {

    /** Every extension that the compliance team declares in {@code regulatory.proto}. */
    public static final ExtensionRegistry REGISTRY = newRegistry();

    private LedgerCodec() {
    }

    /** Parses a proto2 entry with its extensions, or throws {@link IncompleteEntryException}. */
    public static LedgerEntry parse(byte[] bytes) throws InvalidProtocolBufferException {
        return parse(bytes, LedgerEntry.parser());
    }

    /** Parses bytes into any ledger entry type, checking required fields and reading extensions. */
    public static <T extends Message> T parse(byte[] bytes, Parser<T> parser) throws InvalidProtocolBufferException {
        Objects.requireNonNull(bytes, "bytes");
        T message = parser.parsePartialFrom(bytes, REGISTRY);
        if (!message.isInitialized()) {
            throw new IncompleteEntryException(message.findInitializationErrors());
        }
        return message;
    }

    public static Optional<String> taxCode(LedgerEntry entry) {
        return entry.hasExtension(RegulatoryProto.taxCode)
                ? Optional.of(entry.getExtension(RegulatoryProto.taxCode))
                : Optional.empty();
    }

    private static ExtensionRegistry newRegistry() {
        ExtensionRegistry registry = ExtensionRegistry.newInstance();
        RegulatoryProto.registerAllExtensions(registry);
        return registry.getUnmodifiable();
    }
}
