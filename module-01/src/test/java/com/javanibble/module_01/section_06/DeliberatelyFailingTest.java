package com.javanibble.module_01.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountType;
import com.javanibble.module_01.support.TestAccounts;

/**
 * Module 1.6 – every test here FAILS on purpose. Read each failure message.
 * <pre>mvn test -pl module-01 -Dtest=DeliberatelyFailingTest -DexcludedGroups=none</pre>
 * The tag {@code expected-failure-tests} is excluded in the parent POM, so a plain {@code mvn test} skips this class.
 * The run ends with {@code BUILD FAILURE} and five failed tests. That is the expected result.
 */
@Tag("expected-failure-tests")
class DeliberatelyFailingTest {

    @Test
    void twoMessagesThatDifferInOneField() {
        // expected: <id: "acc-1001" ... balance_cents: 100 ...> but was: <id: "acc-1001" ... (no balance_cents)>
        // assertEquals prints both messages in text format, so you can spot the field that differs
        assertEquals(TestAccounts.annaWithBalance(100), TestAccounts.anna());
    }

    @Test
    void parsingTruncatedBytes() throws Exception {
        byte[] bytes = TestAccounts.anna().toByteArray();

        // InvalidProtocolBufferException: While parsing a protocol message, the input ended unexpectedly ...
        Account.parseFrom(Arrays.copyOf(bytes, 12));    // 12 ends inside the IBAN
    }

    @Test
    void settingNull() {
        // NullPointerException, from the generated setter: protobuf fields cannot hold null
        Account.newBuilder().setOwnerName(null);
    }

    @Test
    void anEnumNumberThatTheSchemaDoesNotKnow() {
        Account account = Account.newBuilder().setTypeValue(9).build();

        // expected: <ACCOUNT_TYPE_SAVINGS> but was: <UNRECOGNIZED>; getTypeValue() would still return 9
        assertEquals(AccountType.ACCOUNT_TYPE_SAVINGS, account.getType());
    }

    @Test
    void expectingADefaultInTheTextFormat() {
        // expected: <id: "acc-1" balance_cents: 0 ...> but was: <id: "acc-1" ...>: defaults are never printed
        assertEquals("id: \"acc-1\"\nbalance_cents: 0\n", Account.newBuilder().setId("acc-1").build().toString());
    }
}
