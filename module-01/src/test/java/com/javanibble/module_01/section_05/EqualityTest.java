package com.javanibble.module_01.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.javanibble.accounts.v1.Account;
import com.javanibble.module_01.support.TestAccounts;

/**
 * Module 1.5 lab – messages are value objects.
 * <ul>
 *   <li>{@code equals} compares the type and every field value, like a record.</li>
 *   <li>{@code hashCode} agrees with {@code equals}, so messages work in sets and as map keys.</li>
 *   <li>The order in which you call the setters does not matter.</li>
 *   <li>Messages of different types are never equal, even with the same bytes.</li>
 * </ul>
 * Compare messages, not their bytes: equal messages are not promised to serialize to equal bytes (Module 5.6).
 */
class EqualityTest {

    @Test
    void equalsComparesFieldValues() {
        Account a = TestAccounts.anna();
        Account b = TestAccounts.anna();

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void oneDifferentFieldIsEnough() {
        assertNotEquals(TestAccounts.anna(), TestAccounts.annaWithBalance(1));
    }

    @Test
    void setterOrderDoesNotMatter() {
        Account a = Account.newBuilder().setId("acc-1").setCurrency("EUR").build();
        Account b = Account.newBuilder().setCurrency("EUR").setId("acc-1").build();

        assertEquals(a, b);
    }

    @Test
    void repeatedFieldOrderDoesMatter() {
        Account a = Account.newBuilder().addTags("salary").addTags("joint").build();
        Account b = Account.newBuilder().addTags("joint").addTags("salary").build();

        assertNotEquals(a, b);                                       // a list, not a set
    }

    @Test
    void messagesWorkInSets() {
        Set<Account> seen = new HashSet<>();

        seen.add(TestAccounts.anna());
        seen.add(TestAccounts.anna());                               // an equal copy

        assertEquals(1, seen.size());
        assertTrue(seen.contains(TestAccounts.anna()));
    }

    @Test
    void aMessageDoesNotEqualItsBuilder() {
        Account account = TestAccounts.anna();

        assertNotEquals(account, account.toBuilder());               // compare built messages only
        assertEquals(account, account.toBuilder().build());
    }
}
