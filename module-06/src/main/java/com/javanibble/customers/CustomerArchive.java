package com.javanibble.customers;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

import com.google.protobuf.DiscardUnknownFieldsParser;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;

/**
 * A store of customer records written by different versions of the application.
 * <p>
 * The archive keeps raw bytes and does not care which schema wrote them, just like a database column, a Kafka topic
 * or a cache. Reading with an older or newer schema is how Module 6 tests compatibility. {@link #update} reads, changes
 * and writes back with whatever schema the caller has, which is where unknown fields are kept or lost (Module 6.2):
 * a normal parser keeps them, a {@link DiscardUnknownFieldsParser} drops them.
 */
public final class CustomerArchive {

    private final Map<String, byte[]> records = new HashMap<>();
    private final boolean discardUnknownFields;

    private CustomerArchive(boolean discardUnknownFields) {
        this.discardUnknownFields = discardUnknownFields;
    }

    /** An archive whose updates keep fields the reader's schema does not know. */
    public static CustomerArchive preservingUnknownFields() {
        return new CustomerArchive(false);
    }

    /** An archive whose updates silently drop fields the reader's schema does not know. */
    public static CustomerArchive discardingUnknownFields() {
        return new CustomerArchive(true);
    }

    public void put(String id, Message customer) {
        Objects.requireNonNull(id, "id");
        records.put(id, customer.toByteArray());
    }

    /** Reads the record with the schema of {@code parser}, such as {@code v1.Customer.parser()}. */
    public <T extends Message> T read(String id, Parser<T> parser) {
        byte[] bytes = records.get(id);
        if (bytes == null) {
            throw new IllegalArgumentException("no customer " + id);
        }
        try {
            return (discardUnknownFields ? DiscardUnknownFieldsParser.wrap(parser) : parser).parseFrom(bytes);
        } catch (InvalidProtocolBufferException e) {
            throw new IllegalStateException("customer " + id + " cannot be read with this schema", e);
        }
    }

    /** Read, change and write back, all with the caller's schema. */
    public <T extends Message> T update(String id, Parser<T> parser, UnaryOperator<T> change) {
        T updated = change.apply(read(id, parser));
        put(id, updated);
        return updated;
    }

    public byte[] rawBytes(String id) {
        byte[] bytes = records.get(id);
        if (bytes == null) {
            throw new IllegalArgumentException("no customer " + id);
        }
        return bytes.clone();
    }
}
