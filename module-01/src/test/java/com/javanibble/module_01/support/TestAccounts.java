package com.javanibble.module_01.support;

import com.javanibble.accounts.Accounts;
import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;
import com.javanibble.accounts.v1.AccountType;

/** Ready-made accounts, so tests only spell out what they change. */
public final class TestAccounts {

    public static final String ANNA_IBAN = "NL91ABNA0417164300";
    public static final String JAN_IBAN = "DE89370400440532013000";

    private TestAccounts() {
    }

    /** Anna's ACTIVE current account {@code acc-1001}, EUR, balance 0. */
    public static Account anna() {
        return Accounts.open("acc-1001", ANNA_IBAN, "Anna de Vries", AccountType.ACCOUNT_TYPE_CURRENT, "EUR");
    }

    /** Anna's account with a balance, in cents. */
    public static Account annaWithBalance(long cents) {
        return anna().toBuilder().setBalanceCents(cents).build();
    }

    /** Jan's savings account {@code acc-2001}, BLOCKED, with 500.00 EUR on it. */
    public static Account janBlocked() {
        return Accounts.open("acc-2001", JAN_IBAN, "Jan Jansen", AccountType.ACCOUNT_TYPE_SAVINGS, "EUR")
                .toBuilder()
                .setStatus(AccountStatus.ACCOUNT_STATUS_BLOCKED)
                .setBalanceCents(50_000)
                .build();
    }
}
