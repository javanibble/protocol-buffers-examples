package com.javanibble.module_01.section_02;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.javanibble.accounts.AccountNotActiveException;
import com.javanibble.accounts.AccountStore;
import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;
import com.javanibble.module_01.support.TestAccounts;

/**
 * Module 1.2 lab – messages are immutable; builders are how you change them.
 * <ul>
 *   <li>A message has getters only. Setters live on its {@code Builder}.</li>
 *   <li>{@code toBuilder()} copies a message into a new builder; the original never changes.</li>
 *   <li>{@code build()} takes a snapshot: changing the builder afterwards doesn't touch built messages.</li>
 *   <li>{@code clearX()} resets one field; {@code mergeFrom()} copies the fields that are set in another message.</li>
 * </ul>
 * Immutable messages are safe to share between threads and to use as map keys.
 */
class BuildersTest {

    @Test
    void messagesHaveNoSetters() throws Exception {
        assertThrows(NoSuchMethodException.class, () -> Account.class.getMethod("setOwnerName", String.class));

        // the builder has them
        assertEquals("setOwnerName", Account.Builder.class.getMethod("setOwnerName", String.class).getName());
    }

    @Test
    void toBuilderMakesAChangedCopy() {
        Account original = TestAccounts.anna();

        Account renamed = original.toBuilder().setOwnerName("Anna van Dijk").build();

        assertEquals("Anna van Dijk", renamed.getOwnerName());
        assertEquals("Anna de Vries", original.getOwnerName());     // untouched
        assertEquals(original.getIban(), renamed.getIban());       // everything else was copied
    }

    @Test
    void buildTakesASnapshot() {
        Account.Builder builder = Account.newBuilder().setId("acc-1");
        Account first = builder.build();

        builder.setId("acc-2");
        Account second = builder.build();

        assertEquals("acc-1", first.getId());                      // not affected by the later change
        assertEquals("acc-2", second.getId());
    }

    @Test
    void settersChainAndRepeatedFieldsHaveAddMethods() {
        Account account = Account.newBuilder()
                .setId("acc-1")
                .addTags("salary")                                  // one element
                .addAllTags(List.of("joint", "online"))             // several at once
                .build();

        assertEquals(List.of("salary", "joint", "online"), account.getTagsList());
        assertEquals(3, account.getTagsCount());
        assertEquals("joint", account.getTags(1));
    }

    @Test
    void clearResetsOneField() {
        Account account = TestAccounts.anna().toBuilder()
                .clearOwnerName()
                .build();

        assertEquals("", account.getOwnerName());                   // back to the default
        assertEquals("acc-1001", account.getId());
    }

    @Test
    void mergeFromCopiesOnlyWhatIsSet() {
        Account base = Account.newBuilder().setId("acc-1").setOwnerName("Anna").addTags("salary").build();
        Account patch = Account.newBuilder().setOwnerName("Anna van Dijk").addTags("joint").build();

        Account merged = base.toBuilder().mergeFrom(patch).build();

        assertEquals("acc-1", merged.getId());                      // patch's empty id did not overwrite it
        assertEquals("Anna van Dijk", merged.getOwnerName());       // set scalars overwrite
        assertEquals(List.of("salary", "joint"), merged.getTagsList());  // repeated fields are appended
    }

    @Test
    void theStoreSavesAChangedCopy() {
        AccountStore store = new AccountStore();
        Account before = TestAccounts.anna();
        store.save(before);

        Account after = store.deposit("acc-1001", 2_500);

        assertEquals(2_500, after.getBalanceCents());
        assertEquals(0, before.getBalanceCents());                  // the message we saved did not change
        assertEquals(after, store.find("acc-1001").orElseThrow());
    }

    @Test
    void aFailedDepositChangesNothing() {
        AccountStore store = new AccountStore();
        store.save(TestAccounts.janBlocked());
        byte[] bytesBefore = store.rawBytes("acc-2001");

        var e = assertThrows(AccountNotActiveException.class, () -> store.deposit("acc-2001", 1_000));

        assertEquals(AccountStatus.ACCOUNT_STATUS_BLOCKED, e.status());
        assertEquals(50_000, store.find("acc-2001").orElseThrow().getBalanceCents());
        assertArrayEquals(bytesBefore, store.rawBytes("acc-2001"));     // not a byte was written
    }
}
