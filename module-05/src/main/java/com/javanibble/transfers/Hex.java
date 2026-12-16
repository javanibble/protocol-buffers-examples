package com.javanibble.transfers;

import java.util.HexFormat;

/** Shows bytes the way the protobuf encoding guide does: lower-case hex pairs separated by spaces, {@code "08 96 01"}. */
public final class Hex {

    private static final HexFormat FORMAT = HexFormat.ofDelimiter(" ");

    private Hex() {
    }

    public static String of(byte[] bytes) {
        return FORMAT.formatHex(bytes);
    }

    /** The reverse of {@link #of}: {@code "08 96 01"} to three bytes. */
    public static byte[] parse(String hex) {
        return FORMAT.parseHex(hex);
    }
}
