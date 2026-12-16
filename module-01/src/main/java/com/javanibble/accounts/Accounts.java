package com.javanibble.accounts;

import java.math.BigInteger;
import java.util.Objects;
import java.util.regex.Pattern;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;
import com.javanibble.accounts.v1.AccountType;

/**
 * Static factory for new {@link Account} messages.
 * <p>
 * A generated message accepts any value its fields can hold: an empty IBAN, a negative balance, an
 * {@code ACCOUNT_TYPE_UNSPECIFIED}. Protocol Buffers describes the shape of data, not its rules. This factory is where
 * the account rules live, so the tests can contrast "valid for protobuf" with "valid for the bank" (Module 1.1, 1.6).
 */
public final class Accounts {

    private static final Pattern IBAN_SHAPE = Pattern.compile("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}");

    private Accounts() {
    }

    /** Opens an ACTIVE account with a zero balance, after checking the IBAN, the owner and the type. */
    public static Account open(String id, String iban, String ownerName, AccountType type, String currency) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(currency, "currency");
        if (!isValidIban(iban)) {
            throw new IllegalArgumentException("invalid IBAN: " + iban);
        }
        if (ownerName.isBlank()) {
            throw new IllegalArgumentException("owner name must not be blank");
        }
        if (type == AccountType.ACCOUNT_TYPE_UNSPECIFIED || type == AccountType.UNRECOGNIZED) {
            throw new IllegalArgumentException("account type must be CURRENT or SAVINGS, was " + type);
        }
        return Account.newBuilder()
                .setId(id)
                .setIban(iban)
                .setOwnerName(ownerName)
                .setType(type)
                .setStatus(AccountStatus.ACCOUNT_STATUS_ACTIVE)
                .setCurrency(currency)
                .build();                       // balance_cents is left at its default: 0
    }

    /** ISO 13616 check: the shape, then the mod-97 checksum. */
    public static boolean isValidIban(String iban) {
        if (iban == null || !IBAN_SHAPE.matcher(iban).matches()) {
            return false;
        }
        var rearranged = iban.substring(4) + iban.substring(0, 4);
        var digits = new StringBuilder();
        for (char c : rearranged.toCharArray()) {
            digits.append(Character.getNumericValue(c));    // 'A' -> 10 ... 'Z' -> 35
        }
        return new BigInteger(digits.toString()).mod(BigInteger.valueOf(97)).intValue() == 1;
    }
}
