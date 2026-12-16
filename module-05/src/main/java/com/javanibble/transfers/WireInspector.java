package com.javanibble.transfers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.protobuf.ByteString;
import com.google.protobuf.CodedInputStream;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.WireFormat;

/**
 * Decodes raw protobuf bytes into a list of (field number, wire type, value) records, <em>without a schema</em>.
 * <p>
 * This is what any reader sees before it knows the message type: tags and values, nothing else. It lets the tests in
 * Module 5 show that field names never travel, that every value is one of four wire types, and that a LEN value could
 * be a string, bytes, a nested message or a packed list: only the schema can tell which.
 */
public final class WireInspector {

    /** The wire types of the encoding guide. The group types 3 and 4 are deprecated and not decoded here. */
    public enum WireType {
        VARINT(WireFormat.WIRETYPE_VARINT),
        I64(WireFormat.WIRETYPE_FIXED64),
        LEN(WireFormat.WIRETYPE_LENGTH_DELIMITED),
        I32(WireFormat.WIRETYPE_FIXED32);

        private final int id;

        WireType(int id) {
            this.id = id;
        }

        public int id() {
            return id;
        }

        static WireType of(int id) throws InvalidProtocolBufferException {
            for (WireType type : values()) {
                if (type.id == id) {
                    return type;
                }
            }
            throw new InvalidProtocolBufferException("unsupported wire type " + id);
        }
    }

    /**
     * One field as found on the wire. {@code value} is a {@code Long} for VARINT, I64 and I32 (unsigned, as raw bits),
     * and a {@code ByteString} for LEN.
     */
    public record WireField(int number, WireType type, Object value) {

        public long asLong() {
            return (Long) value;
        }

        public ByteString asBytes() {
            return (ByteString) value;
        }
    }

    private WireInspector() {
    }

    public static List<WireField> inspect(byte[] bytes) throws InvalidProtocolBufferException {
        CodedInputStream in = CodedInputStream.newInstance(bytes);
        List<WireField> fields = new ArrayList<>();
        try {
            int tag;
            while ((tag = in.readTag()) != 0) {                     // 0 means: end of input
                int number = WireFormat.getTagFieldNumber(tag);     // tag >>> 3
                WireType type = WireType.of(WireFormat.getTagWireType(tag));   // tag & 7
                Object value = switch (type) {
                    case VARINT -> in.readRawVarint64();
                    case I64 -> in.readRawLittleEndian64();
                    case LEN -> in.readBytes();
                    case I32 -> Integer.toUnsignedLong(in.readRawLittleEndian32());
                };
                fields.add(new WireField(number, type, value));
            }
        } catch (InvalidProtocolBufferException e) {
            throw e;
        } catch (IOException e) {
            throw new IllegalStateException("reading from a byte array cannot fail with I/O", e);
        }
        return List.copyOf(fields);
    }
}
