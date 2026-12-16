package com.javanibble.ledger;

import java.util.Objects;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;

/**
 * Moves ledger entries between the proto2, Edition 2023 and proto3 versions of the schema (Module 9.5).
 * <p>
 * It converts through bytes on purpose, because that is what happens between two services on different versions: the
 * schemas only have to agree on the wire format. Required fields are still checked on the way in, by
 * {@link LedgerCodec}, and extensions the target type does not know travel along as unknown fields.
 */
public final class LedgerMigration {

    private LedgerMigration() {
    }

    public static <T extends Message> T convert(Message from, Parser<T> to) throws InvalidProtocolBufferException {
        Objects.requireNonNull(from, "from");
        return LedgerCodec.parse(from.toByteArray(), to);
    }
}
