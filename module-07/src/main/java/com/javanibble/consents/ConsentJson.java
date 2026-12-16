package com.javanibble.consents;

import java.util.Objects;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.MessageOrBuilder;
import com.google.protobuf.TypeRegistry;
import com.google.protobuf.util.JsonFormat;

import com.javanibble.consents.v1.Consent;
import com.javanibble.consents.v1.ConsentEvent;
import com.javanibble.consents.v1.ConsentRevoked;

/**
 * The JSON codec the consent API uses towards third-party providers.
 * <p>
 * {@code JsonFormat} builds an immutable printer and parser, so one configured instance can be shared. The codec
 * registers the payload types in a {@link TypeRegistry}, without which an {@code Any} cannot be printed or parsed
 * (Module 7.4). {@link #strict()} rejects unknown JSON fields; {@link #lenient()} ignores them, which is what a client
 * should do so that a newer server can add fields (Module 7.3). Parse errors are wrapped in
 * {@link InvalidConsentJsonException}, which keeps protobuf's message.
 */
public final class ConsentJson {

    /** The types that may appear inside an Any. */
    public static final TypeRegistry TYPES = TypeRegistry.newBuilder()
            .add(Consent.getDescriptor())
            .add(ConsentRevoked.getDescriptor())
            .build();

    private final JsonFormat.Printer printer;
    private final JsonFormat.Parser parser;

    private ConsentJson(JsonFormat.Parser parser) {
        this.printer = JsonFormat.printer().usingTypeRegistry(TYPES).omittingInsignificantWhitespace();
        this.parser = parser.usingTypeRegistry(TYPES);
    }

    /** Rejects JSON with fields the schema does not know. */
    public static ConsentJson strict() {
        return new ConsentJson(JsonFormat.parser());
    }

    /** Skips JSON fields the schema does not know. */
    public static ConsentJson lenient() {
        return new ConsentJson(JsonFormat.parser().ignoringUnknownFields());
    }

    /** One line of JSON, as sent on the wire. */
    public String print(MessageOrBuilder message) {
        try {
            return printer.print(message);
        } catch (InvalidProtocolBufferException e) {
            throw new IllegalStateException("cannot print " + message.getDescriptorForType().getFullName(), e);
        }
    }

    public Consent parseConsent(String json) {
        return parse(json, Consent.newBuilder());
    }

    public ConsentEvent parseEvent(String json) {
        return parse(json, ConsentEvent.newBuilder());
    }

    @SuppressWarnings("unchecked")
    private <T extends Message> T parse(String json, Message.Builder builder) {
        Objects.requireNonNull(json, "json");
        try {
            parser.merge(json, builder);
            return (T) builder.build();
        } catch (InvalidProtocolBufferException e) {
            throw new InvalidConsentJsonException(e.getMessage(), e);
        }
    }
}
