# Module 2: Scalar Types and Collections

This module covers the building blocks of a schema: the numeric scalar types and how they map to Java, exact money without floating point, strings and bytes, enums, repeated fields, maps and nested messages.

## Table of Contents

- [Module 2: Scalar Types and Collections](#module-2-scalar-types-and-collections)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Payments](#the-domain-payments)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Numeric Types](#section-1-numeric-types)
    - [Section 2: Strings and Bytes](#section-2-strings-and-bytes)
    - [Section 3: Enums](#section-3-enums)
    - [Section 4: Repeated Fields](#section-4-repeated-fields)
    - [Section 5: Maps](#section-5-maps)
    - [Section 6: Nested Messages](#section-6-nested-messages)

## The Domain: Payments

| Class | What it is | Rules |
| --- | --- | --- |
| [`payment.proto`](src/main/protobuf/payments/v1/payment.proto) | `Money`, `Payment` (with nested `Party` and `Address`), `PaymentBatch`, the enums `PaymentStatus` and `Scheme`, and `Scalars` (one field of every scalar type, for Section 1) | `Scheme` has an alias and a reserved number and name |
| [`MoneyConverter`](src/main/java/com/javanibble/payments/MoneyConverter.java) | `BigDecimal` ↔ `Money` (units + nanos) | At most 9 decimals; nanos within ±999,999,999; units and nanos must have the same sign |
| [`PaymentSigner`](src/main/java/com/javanibble/payments/PaymentSigner.java) | HMAC-SHA256 signatures in the `bytes signature` field | The secret must be at least 16 bytes; the signature covers every field except itself |
| [`PaymentBatches`](src/main/java/com/javanibble/payments/PaymentBatches.java) | Adds payments to batches, totals them, and decides if a status is final | Rejects a payment without an amount, a duplicate id (`DuplicatePaymentException`) and a total above the currency limit (`LimitExceededException`) |

## Test Helpers

[`SamplePayments`](src/test/java/com/javanibble/module_02/support/SamplePayments.java) builds valid PENDING SEPA payments from Anna to Jan: `payment(id, amount, currency)` and the shortcut `eur(id, amount)`.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-02` | 50 tests pass |
| Run one section | `mvn test -pl module-02 -Dtest='com/javanibble/module_02/section_01/*'` | 14 tests pass |

## Sections

### Section 1: Numeric Types

#### What You Will Learn

[`NumericTypesTest`](src/test/java/com/javanibble/module_02/section_01/NumericTypesTest.java) sets each numeric field of `Scalars` and looks at the Java value and the encoded size. You'll learn:

* 32-bit types map to `int` and 64-bit types map to `long`, and they hold the full Java range, from `Integer.MIN_VALUE` to `Long.MAX_VALUE` (lines 31-32).
* Unsigned types have no unsigned Java type to map to. A `uint32` with every bit set reads as `-1` in Java (line 42), and you need `Integer.toUnsignedString` or `Long.toUnsignedString` to see the value it stands for (lines 43-44).
* `float` and `double` are binary floating point. `0.1f` is not `0.1` once widened (line 51), and even a `double` holds `0.1 + 0.2` as `0.30000000000000004` (line 59), which is why money needs another type.
* The type decides the size on the wire. A negative `int32` always takes 10 bytes plus the tag, `sint32` takes 1, and `sfixed32` always takes 4 (lines 74-76). For small positive numbers a varint is tiny and `fixed64` is wasteful (lines 84-85). Module 5.2 shows the bytes.

[`MoneyTest`](src/test/java/com/javanibble/module_02/section_01/MoneyTest.java) tests [`MoneyConverter`](src/main/java/com/javanibble/payments/MoneyConverter.java), the exact alternative to `double`. You'll learn:

* An amount splits into two integers: whole `units` and `nanos` (billionths). `125.50` is `125` and `500000000`, and for `-1.25` both parts are negative (lines 26-37, with the cases in lines 28-31). The converter rounds the units towards zero so the signs match (`MoneyConverter` line 31).
* The round trip is exact: `0.30` comes back as `0.30` (line 46).
* More precision than nanos can hold is rejected rather than rounded (lines 51-54).
* The schema cannot express the rules. Protobuf happily builds `units: 1, nanos: -500000000`; the converter refuses it when reading (lines 59-63).

Overall, each scalar type is a choice about range, sign and size on the wire, and none of them is a decimal, so money is built from integers.

### Section 2: Strings and Bytes

#### What You Will Learn

[`StringsAndBytesTest`](src/test/java/com/javanibble/module_02/section_02/StringsAndBytesTest.java) contrasts text with raw bytes and signs a payment with [`PaymentSigner`](src/main/java/com/javanibble/payments/PaymentSigner.java). You'll learn:

* A `string` is sent as UTF-8. `"Zoë"` has 3 Java characters but 4 bytes, which `getRemittanceInfoBytes()` shows (lines 38-39).
* proto3 checks that a `string` is valid UTF-8 when parsing. The byte `0xFF` in `string_value` throws "Protocol message had invalid UTF-8." (lines 44-48), while the same byte in the `bytes` field is fine (lines 53-57).
* A `bytes` field is a `ByteString`, which is immutable. Changing the source array after `copyFrom` does nothing to it, and `toByteArray()` hands out a copy (lines 65-70).
* `ByteString` has helpers for UTF-8, slicing and emptiness, and `ByteString.EMPTY` is a bytes field's default (lines 77-80).
* `bytes` is the type for binary data such as a 32-byte HMAC signature (lines 89-90). The signer signs the payment with `clearSignature()` applied (`PaymentSigner` line 47), so changing any other field, such as the remittance text, makes `verify` fail even though the old signature was copied along (lines 100-101).

Overall, use `string` for text that must be valid UTF-8 and `bytes` for everything else, and remember that both are immutable in Java.

### Section 3: Enums

#### What You Will Learn

[`EnumsTest`](src/test/java/com/javanibble/module_02/section_03/EnumsTest.java) works with `PaymentStatus` and `Scheme`. You'll learn:

* An enum travels as its number. `getNumber()` and `forNumber()` convert, `forNumber` returns `null` for a number it doesn't know, and `valueOf` works with names as with any Java enum (lines 31-34).
* proto3 enums are open. A number the code doesn't know, such as 7 from a newer sender, reads as `UNRECOGNIZED`, but `getStatusValue()` still returns 7 and the number is written out again unchanged (lines 39-45).
* `UNRECOGNIZED` is only for reading. Setting it throws `IllegalArgumentException` (lines 50-53).
* `allow_alias` gives a number two names. `SCHEME_SCT` is the very same Java constant as `SCHEME_SEPA_CREDIT_TRANSFER`, and its `name()` is the first name declared (lines 58-62).
* `reserved` numbers and names are recorded in the descriptor, and protoc refuses to compile a schema that uses them again (lines 69-71).
* A switch over a generated enum needs an `UNRECOGNIZED` case to be exhaustive. [`PaymentBatches.isFinal`](src/main/java/com/javanibble/payments/PaymentBatches.java) treats it as "not final" (line 65 there, lines 76-78 here).

Overall, an enum is a named number, and code that reads enums must be ready for numbers it has never seen.

### Section 4: Repeated Fields

#### What You Will Learn

[`RepeatedFieldsTest`](src/test/java/com/javanibble/module_02/section_04/RepeatedFieldsTest.java) fills the `payments` list of a `PaymentBatch`. You'll learn:

* A repeated field is an ordered list. `getPaymentsCount`, `getPayments(index)` and `getPaymentsList` read it, and the order you added the elements in is kept (lines 37-40).
* The list a message returns is read-only (line 47).
* Builders change lists by index with `setPayments` and `removePayments` (lines 52-59), and `addPaymentsBuilder()` appends an element and returns its builder, so you can fill it in afterwards (lines 66-68).
* [`PaymentBatches.add`](src/main/java/com/javanibble/payments/PaymentBatches.java) returns a new batch and leaves the old one empty (lines 77-78). A duplicate id throws `DuplicatePaymentException` and the batch keeps its single payment (lines 85-89).
* Totals per currency are computed exactly with the `Money` conversion from Section 1 (lines 100-101).

Overall, repeated fields behave like immutable lists on messages and mutable lists on builders.

### Section 5: Maps

#### What You Will Learn

[`MapsTest`](src/test/java/com/javanibble/module_02/section_05/MapsTest.java) uses the `metadata` map of strings and the `currency_limits` map of `Money` messages. You'll learn:

* A map field gets `put`, `putAll`, `contains`, `getOrThrow` and `getOrDefault` methods named after the field (lines 35-43).
* `getMetadataOrThrow` throws `IllegalArgumentException` for a missing key (line 49), not the `NoSuchElementException` you might expect.
* The map a message returns is read-only, and `null` values are rejected (lines 56-57). Putting an existing key overwrites it, and removing a missing key is not an error (lines 61-67).
* Insertion order doesn't affect equality (lines 71-75). Maps have no defined order on the wire, so never compare serialized maps byte for byte.
* A map is syntactic sugar. The descriptor shows a repeated field of generated `MetadataEntry` messages with a key and a value (lines 82-84).
* Values can be messages. [`PaymentBatches.add`](src/main/java/com/javanibble/payments/PaymentBatches.java) reads the EUR limit with `getCurrencyLimitsOrDefault` (line 38 there) and throws `LimitExceededException` with the limit and the attempted total when a second payment would go over it, leaving the batch with one payment (lines 94-99). A currency with no entry has no limit (lines 110-111).

Overall, a map is a convenient lookup table on top of a repeated field of entries, with no promise about order.

### Section 6: Nested Messages

#### What You Will Learn

[`NestedMessagesTest`](src/test/java/com/javanibble/module_02/section_06/NestedMessagesTest.java) works with `Payment.Party` and its nested `Address`. You'll learn:

* A message declared inside another one becomes a nested Java class, and its full name includes the parent: `javanibble.payments.v1.Payment.Party.Address` (lines 30-31).
* Message fields have presence. `hasDebtor()` is false when the field was never set and true when it was set, even to an empty `Party`, unlike a string or a number (lines 39-40). An unset message field still returns the default instance, never `null` (line 41).
* A message setter also accepts a builder, so you can skip `.build()` (line 47).
* `getDebtorBuilder()` changes a nested message in place, creating it if needed; here it reaches two levels deep to set the city and leaves the rest of the debtor alone (lines 57-61).
* `mergeCreditor` merges into the nested message instead of replacing it, so the IBAN stays (lines 70-71), while `clearDebtor()` removes the whole thing (line 78).
* Presence makes rules possible. `PaymentBatches.add` rejects a payment whose `amount` was cleared (lines 85-88). Module 3 shows how to get presence for scalars too.

Overall, nested messages let you model structure, and message fields are the one kind of proto3 field that always knows whether it was set.
