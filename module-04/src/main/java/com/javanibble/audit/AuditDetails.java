package com.javanibble.audit;

import com.google.protobuf.Any;
import com.google.protobuf.Empty;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.Durations;

import com.javanibble.audit.v1.AuditEvent;
import com.javanibble.audit.v1.LoginFailed;
import com.javanibble.audit.v1.LoginSucceeded;
import com.javanibble.audit.v1.TokenIssued;

/**
 * Turns the {@code Any detail} of an audit event into one line of text.
 * <p>
 * An {@code Any} holds a type URL and the bytes of a message. The reader checks the type with {@code is(...)} before
 * it {@code unpack}s, because unpacking as the wrong type throws (Module 4.3). A type this code does not know is not an
 * error: it is described by its type URL, so a newer writer cannot break an older reader.
 */
public final class AuditDetails {

    private AuditDetails() {
    }

    public static String describe(AuditEvent event) {
        Any detail = event.getDetail();
        try {
            if (detail.is(LoginSucceeded.class)) {
                return "login via " + detail.unpack(LoginSucceeded.class).getMethod();
            }
            if (detail.is(LoginFailed.class)) {
                LoginFailed failed = detail.unpack(LoginFailed.class);
                return "login failed (" + failed.getReason() + "), attempt " + failed.getAttempt();
            }
            if (detail.is(TokenIssued.class)) {
                TokenIssued token = detail.unpack(TokenIssued.class);
                return "token for " + token.getClientId() + " " + token.getScopesList()
                        + ", expires in " + Durations.toString(token.getExpiresIn());
            }
            if (detail.is(Empty.class)) {
                return "no details";
            }
        } catch (InvalidProtocolBufferException e) {
            throw new IllegalStateException("detail of " + event.getEventId() + " is corrupt", e);
        }
        return "unknown detail " + detail.getTypeUrl();
    }
}
