package com.javanibble.events;

import java.time.Instant;
import java.util.Objects;

import com.google.protobuf.Any;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.google.protobuf.util.Timestamps;

import com.javanibble.events.v1.AccountClosed;
import com.javanibble.events.v1.EventEnvelope;
import com.javanibble.events.v1.PaymentInitiated;
import com.javanibble.events.v1.PaymentSettled;
import com.javanibble.events.v1.Priority;

/**
 * Wraps events in an {@code EventEnvelope} and writes envelopes as JSON (Module 10.2).
 * <p>
 * The payload is an {@code Any}, so the transport, the audit log and the dead-letter queue all handle one message
 * type. Binary needs nothing more, but JSON has to print the payload's fields, so it needs a {@code TypeRegistry}
 * with every event type: {@link #TYPES}.
 */
public final class EventEnvelopes {

    /** Every payload type an envelope may carry. */
    public static final JsonFormat.TypeRegistry TYPES = JsonFormat.TypeRegistry.newBuilder()
            .add(PaymentInitiated.getDescriptor())
            .add(PaymentSettled.getDescriptor())
            .add(AccountClosed.getDescriptor())
            .build();

    private static final JsonFormat.Printer PRINTER = JsonFormat.printer().usingTypeRegistry(TYPES);
    private static final JsonFormat.Parser PARSER = JsonFormat.parser().usingTypeRegistry(TYPES);

    private EventEnvelopes() {
    }

    public static EventEnvelope wrap(String eventId, String source, Instant occurredAt, Message payload) {
        Objects.requireNonNull(payload, "payload");
        return EventEnvelope.newBuilder()
                .setEventId(Objects.requireNonNull(eventId, "eventId"))
                .setSource(Objects.requireNonNull(source, "source"))
                .setOccurredAt(Timestamps.fromMillis(occurredAt.toEpochMilli()))
                .setPriority(Priority.PRIORITY_NORMAL)
                .setPayload(Any.pack(payload))
                .build();
    }

    /** The type name after the last slash of the payload's type URL, such as {@code javanibble.events.v1.PaymentSettled}. */
    public static String payloadType(EventEnvelope envelope) {
        String url = envelope.getPayload().getTypeUrl();
        return url.substring(url.lastIndexOf('/') + 1);
    }

    public static String toJson(EventEnvelope envelope) throws InvalidProtocolBufferException {
        return PRINTER.print(envelope);
    }

    public static EventEnvelope fromJson(String json) throws InvalidProtocolBufferException {
        EventEnvelope.Builder builder = EventEnvelope.newBuilder();
        PARSER.merge(json, builder);
        return builder.build();
    }
}
