package com.javanibble.module_02.section_02;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;
import org.junit.jupiter.api.Test;

import com.javanibble.module_02.support.SamplePayments;
import com.javanibble.payments.PaymentSigner;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.Scalars;

/**
 * Module 2.2 lab – {@code string} is UTF-8 text, {@code bytes} is anything.
 * <ul>
 *   <li>A {@code string} is sent as UTF-8, so its size on the wire is its UTF-8 length, not {@code length()}.</li>
 *   <li>proto3 rejects a {@code string} field that is not valid UTF-8 when parsing.</li>
 *   <li>{@code bytes} maps to the immutable {@link ByteString}; it copies on the way in and out.</li>
 *   <li>{@code getXBytes()} returns a string field's raw UTF-8 bytes.</li>
 * </ul>
 * Use {@code bytes} for hashes, signatures, keys and nested binary formats; never put Base64 text in it.
 */
class StringsAndBytesTest {

    private static final byte[] SECRET = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);

    @Test
    void stringsAreSentAsUtf8() {
        Payment payment = Payment.newBuilder().setRemittanceInfo("Zoë").build();

        assertEquals(3, payment.getRemittanceInfo().length());          // 3 Java chars
        assertEquals(4, payment.getRemittanceInfoBytes().size());       // 4 UTF-8 bytes: ë takes two
    }

    @Test
    void invalidUtf8InAStringFieldIsRejected() {
        byte[] wire = {0x72, 0x01, (byte) 0xFF};        // field 14 (string_value), length 1, 0xFF is never UTF-8

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Scalars.parseFrom(wire));

        assertEquals("Protocol message had invalid UTF-8.", e.getMessage());
    }

    @Test
    void theSameBytesAreFineInABytesField() throws Exception {
        byte[] wire = {0x7A, 0x01, (byte) 0xFF};        // field 15 (bytes_value), length 1, 0xFF

        Scalars scalars = Scalars.parseFrom(wire);

        assertEquals(ByteString.copyFrom(new byte[] {(byte) 0xFF}), scalars.getBytesValue());
    }

    @Test
    void byteStringIsAnImmutableCopy() {
        byte[] source = {1, 2, 3};
        ByteString bytes = ByteString.copyFrom(source);

        source[0] = 99;                                 // changing the source afterwards ...

        assertEquals(1, bytes.byteAt(0));               // ... does not change the ByteString
        byte[] out = bytes.toByteArray();
        out[1] = 99;                                    // and toByteArray() hands out a copy
        assertEquals(2, bytes.byteAt(1));
    }

    @Test
    void byteStringHelpers() {
        ByteString text = ByteString.copyFromUtf8("EUR");

        assertEquals("EUR", text.toStringUtf8());
        assertTrue(text.isValidUtf8());
        assertEquals(ByteString.copyFromUtf8("EU"), text.substring(0, 2));
        assertTrue(ByteString.EMPTY.isEmpty());                        // the default of a bytes field
    }

    @Test
    void aSignatureIsRawBytes() {
        PaymentSigner signer = new PaymentSigner(SECRET);

        Payment signed = signer.sign(SamplePayments.eur("pay-1", "125.50"));

        assertEquals(32, signed.getSignature().size());                 // HMAC-SHA256 is 32 bytes
        assertTrue(signer.verify(signed));
    }

    @Test
    void changingAnyOtherFieldBreaksTheSignature() {
        PaymentSigner signer = new PaymentSigner(SECRET);
        Payment signed = signer.sign(SamplePayments.eur("pay-1", "125.50"));

        Payment tampered = signed.toBuilder().setRemittanceInfo("Invoice 2026-999").build();

        assertFalse(signer.verify(tampered));
        assertArrayEquals(signed.getSignature().toByteArray(), tampered.getSignature().toByteArray());  // copied along
    }

    @Test
    void aShortSecretIsRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> new PaymentSigner(new byte[8]));

        assertEquals("secret must be at least 16 bytes, was 8", e.getMessage());
    }
}
