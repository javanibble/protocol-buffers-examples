package com.javanibble.module_01.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;
import com.javanibble.accounts.v1.AccountType;

/**
 * Module 1.4 – every field has a default, and getters never return {@code null}.
 * <ul>
 *   <li>Strings default to {@code ""}, numbers to {@code 0}, enums to their zero value, lists to empty.</li>
 *   <li>Setters reject {@code null}: use {@code clearX()} instead.</li>
 *   <li>A field holding its default is not written at all, so it costs zero bytes.</li>
 *   <li>Zero bytes parse to the default instance.</li>
 * </ul>
 * Because a default is never sent, a proto3 {@code int64} cannot tell "0" from "not set". Module 3 covers presence.
 */
class DefaultValuesTest {

    @Test
    void unsetFieldsReturnTheirDefaults() {
        Account account = Account.newBuilder().build();

        assertEquals("", account.getId());
        assertEquals(0L, account.getBalanceCents());
        assertEquals(AccountType.ACCOUNT_TYPE_UNSPECIFIED, account.getType());     // the zero value
        assertEquals(AccountStatus.ACCOUNT_STATUS_UNSPECIFIED, account.getStatus());
        assertTrue(account.getTagsList().isEmpty());
    }

    @Test
    void gettersNeverReturnNull() {
        Account account = Account.getDefaultInstance();

        assertNotNull(account.getOwnerName());
        assertNotNull(account.getTagsList());
    }

    @Test
    void settersRejectNull() {
        Account.Builder builder = Account.newBuilder();

        assertThrows(NullPointerException.class, () -> builder.setOwnerName(null));
        assertThrows(NullPointerException.class, () -> builder.setType(null));
    }

    @Test
    void defaultsCostZeroBytes() {
        Account empty = Account.newBuilder().build();
        Account explicitDefaults = Account.newBuilder()
                .setId("")                                          // set to the default ...
                .setBalanceCents(0)
                .setType(AccountType.ACCOUNT_TYPE_UNSPECIFIED)
                .build();

        assertEquals(0, empty.getSerializedSize());
        assertEquals(0, explicitDefaults.getSerializedSize());      // ... and still nothing is written
        assertEquals(empty, explicitDefaults);                      // no way to tell them apart
    }

    @Test
    void zeroBytesParseToTheDefaultInstance() throws Exception {
        Account parsed = Account.parseFrom(new byte[0]);

        assertEquals(Account.getDefaultInstance(), parsed);
    }

    @Test
    void theDefaultInstanceIsAlsoTheEmptyBuild() {
        assertEquals(Account.getDefaultInstance(), Account.newBuilder().build());
        assertEquals(Account.getDefaultInstance(), Account.getDefaultInstance().getDefaultInstanceForType());
    }
}
