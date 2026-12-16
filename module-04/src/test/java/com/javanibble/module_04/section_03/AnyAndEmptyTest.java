package com.javanibble.module_04.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import com.google.protobuf.Any;
import com.google.protobuf.Empty;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Timestamps;
import org.junit.jupiter.api.Test;

import com.javanibble.audit.AuditDetails;
import com.javanibble.audit.AuditLog;
import com.javanibble.audit.v1.AuditEvent;
import com.javanibble.audit.v1.LoginFailed;
import com.javanibble.audit.v1.LoginSucceeded;
import com.javanibble.module_04.support.TestClock;

/**
 * Module 4.3 lab – {@code google.protobuf.Any} holds a message of any type; {@code Empty} holds nothing.
 * <ul>
 *   <li>{@code Any.pack(message)} stores a type URL and the message's bytes.</li>
 *   <li>{@code is(Type.class)} checks the type; {@code unpack(Type.class)} parses the bytes.</li>
 *   <li>Unpacking as the wrong type throws {@code InvalidProtocolBufferException}.</li>
 *   <li>{@code Empty} is a message with no fields, for "nothing to say" where a message is required.</li>
 * </ul>
 * Any trades type safety for flexibility. If you know all the types up front, a oneof (Module 3.3) is the safer choice.
 */
class AnyAndEmptyTest {

    private static final LoginSucceeded PASSKEY_LOGIN = LoginSucceeded.newBuilder().setMethod("passkey").build();

    @Test
    void packStoresATypeUrlAndBytes() {
        Any any = Any.pack(PASSKEY_LOGIN);

        assertEquals("type.googleapis.com/javanibble.audit.v1.LoginSucceeded", any.getTypeUrl());
        assertEquals(PASSKEY_LOGIN.toByteString(), any.getValue());                  // just the message's bytes
    }

    @Test
    void checkThenUnpack() throws Exception {
        Any any = Any.pack(PASSKEY_LOGIN);

        assertTrue(any.is(LoginSucceeded.class));
        assertFalse(any.is(LoginFailed.class));
        assertEquals(PASSKEY_LOGIN, any.unpack(LoginSucceeded.class));
    }

    @Test
    void unpackingAsTheWrongTypeThrows() {
        Any any = Any.pack(PASSKEY_LOGIN);

        var e = assertThrows(InvalidProtocolBufferException.class, () -> any.unpack(LoginFailed.class));

        assertEquals("Type of the Any message does not match the given class.", e.getMessage());
    }

    @Test
    void aCustomTypeUrlPrefix() {
        Any any = Any.pack(PASSKEY_LOGIN, "types.javanibble.com");

        assertEquals("types.javanibble.com/javanibble.audit.v1.LoginSucceeded", any.getTypeUrl());
        assertTrue(any.is(LoginSucceeded.class));                                    // is() only looks at the type name
    }

    @Test
    void theReaderDispatchesOnTheType() {
        AuditLog log = new AuditLog(TestClock.start());

        AuditEvent ok = log.record("cus-1001", "login.succeeded", Durations.ZERO, PASSKEY_LOGIN, Map.of());
        AuditEvent failed = log.record("cus-1001", "login.failed", Durations.ZERO,
                LoginFailed.newBuilder().setReason("wrong PIN").setAttempt(2).build(), Map.of());
        AuditEvent logout = log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(), Map.of());

        assertEquals("login via passkey", AuditDetails.describe(ok));
        assertEquals("login failed (wrong PIN), attempt 2", AuditDetails.describe(failed));
        assertEquals("no details", AuditDetails.describe(logout));
    }

    @Test
    void anUnknownTypeIsDescribedNotRejected() {
        AuditLog log = new AuditLog(TestClock.start());

        AuditEvent event = log.record("cus-1001", "clock.sync", Durations.ZERO, Timestamps.EPOCH, Map.of());

        assertEquals("unknown detail type.googleapis.com/google.protobuf.Timestamp", AuditDetails.describe(event));
    }

    @Test
    void emptyIsZeroBytesButItsAnyIsNot() {
        assertEquals(0, Empty.getDefaultInstance().getSerializedSize());
        assertEquals(43, Any.pack(Empty.getDefaultInstance()).getSerializedSize());   // 2 + the 41-character type URL
    }
}
