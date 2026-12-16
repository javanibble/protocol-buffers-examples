package com.javanibble.events;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import com.google.protobuf.Any;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;

import com.javanibble.events.v1.EventEnvelope;

/**
 * Sends each envelope's payload to the handler registered for its type (Module 10.2).
 * <p>
 * {@code Any.is(Class)} compares type URLs only, so the router can pick a handler without parsing the payload. Events
 * that no handler wants are not dropped: they go to the dead letters, where an operator can see them.
 */
public final class EventRouter {

    private final Map<Class<? extends Message>, Consumer<Message>> handlers;
    private final List<EventEnvelope> deadLetters = new ArrayList<>();

    private EventRouter(Map<Class<? extends Message>, Consumer<Message>> handlers) {
        this.handlers = Map.copyOf(handlers);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** {@code true} if a handler took the event, {@code false} if it went to the dead letters. */
    public boolean route(EventEnvelope envelope) throws InvalidProtocolBufferException {
        Any payload = envelope.getPayload();
        for (Map.Entry<Class<? extends Message>, Consumer<Message>> handler : handlers.entrySet()) {
            if (payload.is(handler.getKey())) {
                handler.getValue().accept(payload.unpack(handler.getKey()));
                return true;
            }
        }
        deadLetters.add(envelope);
        return false;
    }

    public List<EventEnvelope> deadLetters() {
        return List.copyOf(deadLetters);
    }

    public static final class Builder {

        private final Map<Class<? extends Message>, Consumer<Message>> handlers = new LinkedHashMap<>();

        private Builder() {
        }

        public <T extends Message> Builder on(Class<T> type, Consumer<? super T> handler) {
            Objects.requireNonNull(handler, "handler");
            handlers.put(Objects.requireNonNull(type, "type"), message -> handler.accept(type.cast(message)));
            return this;
        }

        public EventRouter build() {
            return new EventRouter(handlers);
        }
    }
}
