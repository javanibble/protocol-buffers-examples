package com.javanibble.module_01.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.TextFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountType;

/**
 * Module 1.5 – the text format: a readable form of a message, for logs, tests and config files.
 * <ul>
 *   <li>{@code toString()} prints the text format: {@code field_name: value}, one field per line.</li>
 *   <li>Fields holding their default are left out, as on the wire.</li>
 *   <li>{@code TextFormat.printer()} prints on one line; {@code TextFormat.parse()} reads text back.</li>
 * </ul>
 * Use the text format for people, the binary format for machines, and JSON (Module 7) for other systems.
 */
class TextFormatTest {

    private static final Account ACCOUNT = Account.newBuilder()
            .setId("acc-1001")
            .setOwnerName("Anna de Vries")
            .setType(AccountType.ACCOUNT_TYPE_CURRENT)
            .setBalanceCents(12_550)
            .addTags("salary")
            .addTags("joint")
            .build();

    @Test
    void toStringIsTheTextFormat() {
        assertEquals("""
                id: "acc-1001"
                owner_name: "Anna de Vries"
                type: ACCOUNT_TYPE_CURRENT
                balance_cents: 12550
                tags: "salary"
                tags: "joint"
                """, ACCOUNT.toString());                     // snake_case names, enums by name, a repeated field once per value
    }

    @Test
    void defaultsAreLeftOut() {
        String text = Account.newBuilder().setId("acc-1").setBalanceCents(0).build().toString();

        assertEquals("id: \"acc-1\"\n", text);                // no balance_cents: 0
    }

    @Test
    void printOnOneLine() {
        String line = TextFormat.printer().emittingSingleLine(true).printToString(ACCOUNT);

        assertEquals("id: \"acc-1001\" owner_name: \"Anna de Vries\" type: ACCOUNT_TYPE_CURRENT "
                + "balance_cents: 12550 tags: \"salary\" tags: \"joint\"", line);
    }

    @Test
    void parseTextIntoAMessage() throws Exception {
        Account parsed = TextFormat.parse("""
                id: "acc-1001"
                owner_name: "Anna de Vries"
                type: ACCOUNT_TYPE_CURRENT
                balance_cents: 12550
                tags: ["salary", "joint"]
                """, Account.class);                          // a list can also be written in brackets

        assertEquals(ACCOUNT, parsed);
    }

    @Test
    void mergeTextIntoABuilder() throws Exception {
        Account.Builder builder = ACCOUNT.toBuilder();

        TextFormat.merge("balance_cents: 99", builder);       // like mergeFrom, but from text

        assertEquals(99, builder.getBalanceCents());
        assertEquals("acc-1001", builder.getId());
    }

    @Test
    void textFormatIsNotForStorage() {
        // the text format writes names, so it is several times larger than the binary format
        assertTrue(ACCOUNT.toString().length() > 2 * ACCOUNT.getSerializedSize());
    }
}
