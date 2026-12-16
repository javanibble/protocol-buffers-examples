package com.javanibble.module_10.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.InvalidProtocolBufferException;

import com.javanibble.events.InvalidEventException;
import com.javanibble.events.ParseLimits;
import com.javanibble.events.PaymentMapper;
import com.javanibble.events.SafeParser;
import com.javanibble.events.v1.AccountClosed;
import com.javanibble.events.v1.FraudRule;
import com.javanibble.events.v1.PaymentInitiated;
import com.javanibble.module_10.support.SampleEvents;

/**
 * Module 10.3 lab – limits for parsing bytes you do not trust.
 * <ul>
 *   <li>Every parser stops at 100 levels of nested messages, below the outermost one.</li>
 *   <li>{@code CodedInputStream.setRecursionLimit} lowers that limit; {@code setSizeLimit} caps the bytes read.</li>
 *   <li>The size limit only applies to streams: for a byte array, check the length yourself.</li>
 *   <li>A length that points past the end fails cleanly; protobuf does not allocate what the length claims.</li>
 *   <li>Empty input is a valid message, so parsing alone never proves that anything was sent.</li>
 * </ul>
 * Set limits that fit your messages, not protobuf's defaults: those are built to be generous.
 */
class ParserLimitsTest {

    private static final String TOO_DEEP = "Protocol message had too many levels of nesting.  May be malicious.  "
            + "Use setRecursionLimit() to increase the recursion depth limit.";

    @Test
    void theDefaultLimitIs100LevelsOfNesting() throws Exception {
        assertEquals(SampleEvents.nestedRule(100), FraudRule.parseFrom(SampleEvents.nestedRule(100).toByteArray()));

        byte[] tooDeep = SampleEvents.nestedRule(101).toByteArray();               // building and writing it is fine
        var e = assertThrows(InvalidProtocolBufferException.class, () -> FraudRule.parseFrom(tooDeep));
        assertEquals(TOO_DEEP, e.getMessage());
    }

    @Test
    void setALowerRecursionLimit() throws Exception {
        CodedInputStream input = CodedInputStream.newInstance(SampleEvents.nestedRule(11).toByteArray());
        input.setRecursionLimit(10);

        var e = assertThrows(InvalidProtocolBufferException.class, () -> FraudRule.parseFrom(input));
        assertEquals(TOO_DEEP, e.getMessage());
    }

    @Test
    void theSafeParserSetsBothLimits() throws Exception {
        ParseLimits limits = new ParseLimits(1_024, 5);

        assertEquals(SampleEvents.nestedRule(5), SafeParser.parse(SampleEvents.nestedRule(5).toByteArray(), FraudRule.parser(), limits));
        assertThrows(InvalidProtocolBufferException.class,
                () -> SafeParser.parse(SampleEvents.nestedRule(6).toByteArray(), FraudRule.parser(), limits));
    }

    @Test
    void theSizeLimitIsIgnoredForByteArrays() throws Exception {
        byte[] bytes = AccountClosed.newBuilder().setReason("x".repeat(1_000)).build().toByteArray();
        CodedInputStream input = CodedInputStream.newInstance(bytes);
        input.setSizeLimit(100);

        assertEquals(1_000, AccountClosed.parseFrom(input).getReason().length());   // parsed anyway

        var e = assertThrows(InvalidProtocolBufferException.class,
                () -> SafeParser.parse(bytes, AccountClosed.parser(), new ParseLimits(100, 5)));
        assertEquals("message of 1003 bytes is over the limit of 100", e.getMessage());
    }

    @Test
    void theSizeLimitWorksForStreams() {
        byte[] bytes = AccountClosed.newBuilder().setReason("x".repeat(1_000)).build().toByteArray();

        var e = assertThrows(InvalidProtocolBufferException.class,
                () -> SafeParser.parse(new ByteArrayInputStream(bytes), AccountClosed.parser(), new ParseLimits(100, 5)));
        assertTrue(e.getMessage().startsWith("Protocol message was too large.  May be malicious."));
    }

    @Test
    void aLengthPastTheEndFailsCleanly() {
        byte[] lies = {0x0a, (byte) 0xff, (byte) 0xff, (byte) 0xff, 0x07};       // field 1, length 2 GiB - 1, no data

        var e = assertThrows(InvalidProtocolBufferException.class, () -> AccountClosed.parseFrom(lies));
        assertTrue(e.getMessage().startsWith("While parsing a protocol message, the input ended unexpectedly"));
    }

    @Test
    void emptyInputIsAValidMessage() throws Exception {
        PaymentInitiated parsed = SafeParser.parse(new byte[0], PaymentInitiated.parser(), ParseLimits.DEFAULTS);

        assertEquals(PaymentInitiated.getDefaultInstance(), parsed);               // no error at all ...
        assertThrows(InvalidEventException.class, () -> PaymentMapper.fromProto(parsed));   // ... Module 10.1 catches it
    }
}
