package com.javanibble.module_01.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.TextFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.accounts.AccountNotFoundException;
import com.javanibble.accounts.AccountStore;
import com.javanibble.accounts.v1.Account;
import com.javanibble.module_01.support.TestAccounts;

/**
 * Module 1.6 lab – the exceptions protobuf throws, caught and asserted.
 * <ul>
 *   <li>Bad bytes throw the checked {@code InvalidProtocolBufferException} (an {@code IOException}).</li>
 *   <li>Cut-off bytes are reported as "the input ended unexpectedly".</li>
 *   <li>A typo in text format throws {@code TextFormat.ParseException} with its position.</li>
 *   <li>Many wrong byte arrays parse without any error at all: there is no checksum and no end marker.</li>
 * </ul>
 * {@link DeliberatelyFailingTest} lets the same problems fail a test, so you can read the reports.
 */
class FailureMessagesTest {

    @Test
    void truncatedBytes() {
        byte[] bytes = TestAccounts.anna().toByteArray();
        byte[] cut = Arrays.copyOf(bytes, bytes.length - 2);           // ends inside the "EUR" string

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Account.parseFrom(cut));

        assertTrue(e.getMessage().startsWith(
                "While parsing a protocol message, the input ended unexpectedly in the middle of a field."));
    }

    @Test
    void bytesCutAtAFieldBoundaryParseSilently() throws Exception {
        byte[] bytes = TestAccounts.anna().toByteArray();
        byte[] cut = Arrays.copyOf(bytes, bytes.length - 5);           // drops the whole currency field

        Account parsed = Account.parseFrom(cut);                       // no exception

        assertEquals("", parsed.getCurrency());
    }

    @Test
    void anInvalidTag() {
        byte[] garbage = {0x00, 0x01};                           // field number 0 does not exist

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Account.parseFrom(garbage));

        assertEquals("Protocol message contained an invalid tag (zero).", e.getMessage());
    }

    @Test
    void wrongBytesCanParseWithoutError() throws Exception {
        byte[] notAnAccount = {0x68, 0x05};                      // "field 13 holds the number 5": Account has no field 13

        Account parsed = Account.parseFrom(notAnAccount);

        assertEquals(Account.getDefaultInstance().getId(), parsed.getId());   // no known field was filled ...
        assertTrue(parsed.getUnknownFields().hasField(13));                   // ... the bytes were kept as unknown
    }

    @Test
    void aTypoInTextFormat() {
        var e = assertThrows(TextFormat.ParseException.class,
                () -> TextFormat.parse("ownr_name: \"Anna\"", Account.class));

        assertEquals("1:1: Input contains unknown fields and/or extensions:\n"
                + "1:1:\tjavanibble.accounts.v1.Account.ownr_name", e.getMessage());
    }

    @Test
    void theDomainExceptionCarriesTheId() {
        AccountStore store = new AccountStore();

        var e = assertThrows(AccountNotFoundException.class, () -> store.deposit("acc-9999", 100));

        assertEquals("acc-9999", e.id());
        assertEquals(0, store.size());
    }
}
