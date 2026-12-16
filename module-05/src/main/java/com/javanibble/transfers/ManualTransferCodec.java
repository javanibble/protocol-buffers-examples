package com.javanibble.transfers;

import java.io.IOException;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.InvalidProtocolBufferException;

import com.javanibble.transfers.v1.Transfer;

/**
 * Writes and reads a subset of {@link Transfer} by hand, with {@link CodedOutputStream} and {@link CodedInputStream}.
 * <p>
 * Generated code does exactly this, field by field. Doing it once by hand shows the pieces: a tag per field, a
 * type-specific write, defaults skipped, and a read loop that switches on the tag and skips what it does not know
 * (Module 5.4). Only the fields {@code id}, {@code from_iban}, {@code amount_cents} and {@code balance_delta_cents}
 * are handled; the reader skips everything else, as an older reader would.
 */
public final class ManualTransferCodec {

    private ManualTransferCodec() {
    }

    public static byte[] encode(Transfer transfer) {
        byte[] out = new byte[sizeOf(transfer)];                  // size first, so the array is exactly right
        CodedOutputStream stream = CodedOutputStream.newInstance(out);
        try {
            if (transfer.getId() != 0) {
                stream.writeInt64(Transfer.ID_FIELD_NUMBER, transfer.getId());
            }
            if (!transfer.getFromIban().isEmpty()) {
                stream.writeString(Transfer.FROM_IBAN_FIELD_NUMBER, transfer.getFromIban());
            }
            if (transfer.getAmountCents() != 0) {
                stream.writeInt64(Transfer.AMOUNT_CENTS_FIELD_NUMBER, transfer.getAmountCents());
            }
            if (transfer.getBalanceDeltaCents() != 0) {
                stream.writeSInt64(Transfer.BALANCE_DELTA_CENTS_FIELD_NUMBER, transfer.getBalanceDeltaCents());
            }
            stream.checkNoSpaceLeft();
        } catch (IOException e) {
            throw new IllegalStateException("the array was sized with sizeOf", e);
        }
        return out;
    }

    public static int sizeOf(Transfer transfer) {
        int size = 0;
        if (transfer.getId() != 0) {
            size += CodedOutputStream.computeInt64Size(Transfer.ID_FIELD_NUMBER, transfer.getId());
        }
        if (!transfer.getFromIban().isEmpty()) {
            size += CodedOutputStream.computeStringSize(Transfer.FROM_IBAN_FIELD_NUMBER, transfer.getFromIban());
        }
        if (transfer.getAmountCents() != 0) {
            size += CodedOutputStream.computeInt64Size(Transfer.AMOUNT_CENTS_FIELD_NUMBER, transfer.getAmountCents());
        }
        if (transfer.getBalanceDeltaCents() != 0) {
            size += CodedOutputStream.computeSInt64Size(Transfer.BALANCE_DELTA_CENTS_FIELD_NUMBER,
                    transfer.getBalanceDeltaCents());
        }
        return size;
    }

    public static Transfer decode(byte[] bytes) throws InvalidProtocolBufferException {
        CodedInputStream in = CodedInputStream.newInstance(bytes);
        Transfer.Builder builder = Transfer.newBuilder();
        try {
            while (true) {
                int tag = in.readTag();
                switch (tag) {
                    case 0 -> {
                        return builder.build();                        // end of input
                    }
                    case 0x08 -> builder.setId(in.readInt64());                     // field 1, VARINT
                    case 0x12 -> builder.setFromIban(in.readStringRequireUtf8());   // field 2, LEN
                    case 0x20 -> builder.setAmountCents(in.readInt64());            // field 4, VARINT
                    case 0x28 -> builder.setBalanceDeltaCents(in.readSInt64());     // field 5, VARINT + ZigZag
                    default -> {
                        if (!in.skipField(tag)) {                      // false only for an end-group tag
                            return builder.build();
                        }
                    }
                }
            }
        } catch (InvalidProtocolBufferException e) {
            throw e;
        } catch (IOException e) {
            throw new IllegalStateException("reading from a byte array cannot fail with I/O", e);
        }
    }
}
