package com.javanibble.module_10.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.JsonFormat;
import com.google.protobuf.util.Timestamps;

import com.javanibble.events.EventEnvelopes;
import com.javanibble.events.EventRouter;
import com.javanibble.events.PaymentMapper;
import com.javanibble.events.v1.AccountClosed;
import com.javanibble.events.v1.EventEnvelope;
import com.javanibble.events.v1.PaymentInitiated;
import com.javanibble.events.v1.PaymentSettled;
import com.javanibble.module_10.support.SampleEvents;

/**
 * Module 10.2 lab – one envelope for every event, with the payload in an {@code Any}.
 * <ul>
 *   <li>The envelope holds what every event has (id, source, time, headers); {@code Any} holds the rest.</li>
 *   <li>{@code Any.is} checks the type URL without parsing, so routing is cheap.</li>
 *   <li>Events that no handler wants go to dead letters, not to the floor.</li>
 *   <li>Binary needs no registry; JSON does, to print and parse the payload's fields.</li>
 * </ul>
 * Module 4.3 introduced {@code Any}; this is where it earns its place.
 */
class EventEnvelopeTest {

    private static final EventEnvelope INITIATED =
            SampleEvents.envelope(PaymentMapper.toProto(SampleEvents.payment()));
    private static final EventEnvelope CLOSED =
            SampleEvents.envelope(AccountClosed.newBuilder().setIban("NL91ABNA0417164300").setReason("customer request").build());

    @Test
    void wrapAnyEvent() {
        assertEquals("payments-service", INITIATED.getSource());
        assertEquals(SampleEvents.NOW.toEpochMilli(), Timestamps.toMillis(INITIATED.getOccurredAt()));
        assertEquals("type.googleapis.com/javanibble.events.v1.PaymentInitiated", INITIATED.getPayload().getTypeUrl());
        assertEquals("javanibble.events.v1.PaymentInitiated", EventEnvelopes.payloadType(INITIATED));
    }

    @Test
    void unpackOnlyAsTheRightType() throws Exception {
        assertTrue(INITIATED.getPayload().is(PaymentInitiated.class));
        assertEquals("P-1", INITIATED.getPayload().unpack(PaymentInitiated.class).getPaymentId());

        var e = assertThrows(InvalidProtocolBufferException.class,
                () -> INITIATED.getPayload().unpack(PaymentSettled.class));
        assertEquals("Type of the Any message does not match the given class.", e.getMessage());
    }

    @Test
    void routeByType() throws Exception {
        List<String> handled = new ArrayList<>();
        EventRouter router = EventRouter.builder()
                .on(PaymentInitiated.class, event -> handled.add("initiated " + event.getPaymentId()))
                .on(PaymentSettled.class, event -> handled.add("settled " + event.getPaymentId()))
                .build();

        assertTrue(router.route(INITIATED));
        assertEquals(List.of("initiated P-1"), handled);
    }

    @Test
    void eventsWithoutAHandlerBecomeDeadLetters() throws Exception {
        EventRouter router = EventRouter.builder().on(PaymentInitiated.class, event -> { }).build();

        assertFalse(router.route(CLOSED));
        assertEquals(List.of(CLOSED), router.deadLetters());
    }

    @Test
    void theEnvelopeTravelsWithoutItsPayloadClass() throws Exception {
        EventEnvelope received = EventEnvelope.parseFrom(INITIATED.toByteArray());

        assertEquals(INITIATED, received);                                     // the payload is still bytes
        assertEquals(PaymentMapper.toProto(SampleEvents.payment()).toByteString(), received.getPayload().getValue());
    }

    @Test
    void jsonNeedsATypeRegistry() throws Exception {
        var e = assertThrows(InvalidProtocolBufferException.class, () -> JsonFormat.printer().print(CLOSED));
        assertEquals("Cannot find type for url: type.googleapis.com/javanibble.events.v1.AccountClosed", e.getMessage());

        String json = EventEnvelopes.toJson(CLOSED);
        assertTrue(json.contains("\"@type\": \"type.googleapis.com/javanibble.events.v1.AccountClosed\""));
        assertTrue(json.contains("\"reason\": \"customer request\""));
    }

    @Test
    void jsonRoundTrip() throws Exception {
        assertEquals(INITIATED, EventEnvelopes.fromJson(EventEnvelopes.toJson(INITIATED)));
    }
}
