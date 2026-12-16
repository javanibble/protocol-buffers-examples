package com.javanibble.customers;

import com.javanibble.customers.v1.CustomerProfile;

/**
 * Decides how much a customer may transfer per day, from the {@code optional int64 daily_limit_cents} field.
 * <p>
 * The rule needs three states: no limit set (the bank default applies), a limit of 0 (transfers are blocked) and any
 * other limit. Only a field with explicit presence can carry all three (Module 3.2).
 */
public final class TransferLimits {

    /** 10,000.00 EUR, in cents. */
    public static final long BANK_DEFAULT_LIMIT_CENTS = 1_000_000;

    private TransferLimits() {
    }

    public static long effectiveLimitCents(CustomerProfile profile) {
        return profile.hasDailyLimitCents() ? profile.getDailyLimitCents() : BANK_DEFAULT_LIMIT_CENTS;
    }

    /** Throws {@link DailyLimitExceededException} when {@code amountCents} is above the effective limit. */
    public static void check(CustomerProfile profile, long amountCents) {
        long limit = effectiveLimitCents(profile);
        if (amountCents > limit) {
            throw new DailyLimitExceededException(profile.getCustomerId(), limit, amountCents);
        }
    }
}
