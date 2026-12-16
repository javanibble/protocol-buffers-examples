package com.javanibble.payments;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.google.protobuf.ByteString;

import com.javanibble.payments.v1.Payment;

/**
 * Signs payments with HMAC-SHA256 and stores the signature in the {@code bytes signature} field.
 * <p>
 * A signature is raw binary, not text, which is why the field is {@code bytes} and its Java type is the immutable
 * {@link ByteString} (Module 2.2). The signature covers the serialized payment <em>without</em> the signature field,
 * so any change to another field makes {@link #verify} return false.
 */
public final class PaymentSigner {

    private final SecretKeySpec key;

    public PaymentSigner(byte[] secret) {
        Objects.requireNonNull(secret, "secret");
        if (secret.length < 16) {
            throw new IllegalArgumentException("secret must be at least 16 bytes, was " + secret.length);
        }
        this.key = new SecretKeySpec(secret.clone(), "HmacSHA256");
    }

    /** A copy of the payment with its signature field set. */
    public Payment sign(Payment payment) {
        return payment.toBuilder().setSignature(mac(payment)).build();
    }

    public boolean verify(Payment payment) {
        if (payment.getSignature().isEmpty()) {
            return false;
        }
        // constant-time comparison, so timing reveals nothing about the expected signature
        return MessageDigest.isEqual(mac(payment).toByteArray(), payment.getSignature().toByteArray());
    }

    private ByteString mac(Payment payment) {
        byte[] unsigned = payment.toBuilder().clearSignature().build().toByteArray();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return ByteString.copyFrom(mac.doFinal(unsigned));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
