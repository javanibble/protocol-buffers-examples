package com.javanibble.module_01.section_01;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.javanibble.accounts.AccountStore;
import com.javanibble.accounts.Accounts;
import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;
import com.javanibble.accounts.v1.AccountType;

/**
 * Module 1.1 lab – build a message, turn it into bytes and read it back.
 * <ul>
 *   <li>{@code account.proto} is compiled into {@code Account} by protoc during {@code generate-sources}.</li>
 *   <li>Messages are made with {@code Account.newBuilder()...build()}.</li>
 *   <li>{@code toByteArray()} writes the binary format; {@code Account.parseFrom(bytes)} reads it.</li>
 *   <li>A round trip gives an equal message, not the same object.</li>
 * </ul>
 * The bytes carry field numbers and values only, never field names: you need the schema to read them.
 */
class FirstMessageTest {

    @Test
    void buildAMessage() {
        Account account = Account.newBuilder()
                .setId("acc-1001")
                .setIban("NL91ABNA0417164300")
                .setOwnerName("Anna de Vries")
                .setType(AccountType.ACCOUNT_TYPE_CURRENT)
                .setBalanceCents(12_550)                    // 125.50 in cents
                .setCurrency("EUR")
                .build();

        assertEquals("acc-1001", account.getId());
        assertEquals("Anna de Vries", account.getOwnerName());
        assertEquals(12_550, account.getBalanceCents());
        assertEquals(AccountType.ACCOUNT_TYPE_CURRENT, account.getType());
    }

    @Test
    void serializeToBytes() {
        Account account = Account.newBuilder().setId("acc-1001").setCurrency("EUR").build();

        byte[] bytes = account.toByteArray();

        assertEquals(account.getSerializedSize(), bytes.length);
        assertEquals(15, bytes.length);       // 1 tag + 1 length + 8 chars, then 1 tag + 1 length + 3 chars
    }

    @Test
    void parseTheBytesBack() throws Exception {
        Account original = Account.newBuilder().setId("acc-1001").setBalanceCents(12_550).build();
        byte[] bytes = original.toByteArray();

        Account parsed = Account.parseFrom(bytes);

        assertEquals(original, parsed);                     // equal values ...
        assertNotSame(original, parsed);                    // ... in a new object
        assertArrayEquals(bytes, parsed.toByteArray());     // and it writes the same bytes again
    }

    @Test
    void theFactoryAppliesTheBankRules() {
        Account account = Accounts.open("acc-1001", "NL91ABNA0417164300", "Anna de Vries",
                AccountType.ACCOUNT_TYPE_CURRENT, "EUR");

        assertEquals(AccountStatus.ACCOUNT_STATUS_ACTIVE, account.getStatus());
        assertEquals(0, account.getBalanceCents());
    }

    @Test
    void protobufAcceptsWhatTheBankRejects() {
        // protobuf is happy with an empty IBAN ...
        Account account = Account.newBuilder().setId("acc-1").setIban("").build();
        assertEquals("", account.getIban());

        // ... the bank's factory is not
        var e = assertThrows(IllegalArgumentException.class, () -> Accounts.open(
                "acc-1", "NL00ABNA0000000000", "Anna", AccountType.ACCOUNT_TYPE_CURRENT, "EUR"));
        assertEquals("invalid IBAN: NL00ABNA0000000000", e.getMessage());
    }

    @Test
    void theStoreKeepsBytesAndParsesOnRead() {
        AccountStore store = new AccountStore();
        Account account = Accounts.open("acc-1001", "NL91ABNA0417164300", "Anna de Vries",
                AccountType.ACCOUNT_TYPE_CURRENT, "EUR");

        int written = store.save(account);

        assertEquals(account.getSerializedSize(), written);
        assertEquals(account, store.find("acc-1001").orElseThrow());
        assertTrue(store.find("acc-9999").isEmpty());
    }
}
