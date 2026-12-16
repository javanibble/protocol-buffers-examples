# Module 1: Foundations

This module covers the first steps with Protocol Buffers in Java: writing a `.proto` file, letting Maven generate the Java classes, building messages, turning them into bytes and back, what the generated code looks like, how defaults work, how messages compare and print, and how to read the errors protobuf reports.

## Table of Contents

- [Module 1: Foundations](#module-1-foundations)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Accounts](#the-domain-accounts)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Your First Message](#section-1-your-first-message)
    - [Section 2: Builders and Immutability](#section-2-builders-and-immutability)
    - [Section 3: The Generated Code](#section-3-the-generated-code)
    - [Section 4: Default Values](#section-4-default-values)
    - [Section 5: Equality and Text Format](#section-5-equality-and-text-format)
    - [Section 6: Reading Failures](#section-6-reading-failures)

## The Domain: Accounts

| Class | What it is | Rules |
| --- | --- | --- |
| [`account.proto`](src/main/protobuf/accounts/v1/account.proto) | The schema: `Account`, `AccountType`, `AccountStatus` | proto3; the protobuf-maven-plugin compiles it into `com.javanibble.accounts.v1` |
| [`Accounts`](src/main/java/com/javanibble/accounts/Accounts.java) | Static factory for new accounts | Rejects an invalid IBAN (shape and mod-97 checksum), a blank owner and an unspecified type; new accounts are ACTIVE with balance 0 |
| [`AccountStore`](src/main/java/com/javanibble/accounts/AccountStore.java) | In-memory store that keeps every account as bytes | `deposit` only works on ACTIVE accounts and positive amounts; a failed deposit writes nothing |
| [`AccountNotFoundException`](src/main/java/com/javanibble/accounts/AccountNotFoundException.java), [`AccountNotActiveException`](src/main/java/com/javanibble/accounts/AccountNotActiveException.java) | Domain exceptions | Carry the account id (and status) for assertions |

## Test Helpers

[`TestAccounts`](src/test/java/com/javanibble/module_01/support/TestAccounts.java) gives ready-made accounts: `anna()` (ACTIVE, balance 0), `annaWithBalance(cents)` and `janBlocked()` (BLOCKED, 500.00 EUR).

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-01` | 46 tests pass |
| Run the deliberately failing tests | `mvn test -pl module-01 -Dtest=DeliberatelyFailingTest -DexcludedGroups=none` | 5 tests fail on purpose (3 failures, 2 errors), and Maven reports `BUILD FAILURE` |

## Sections

### Section 1: Your First Message

#### What You Will Learn

[`FirstMessageTest`](src/test/java/com/javanibble/module_01/section_01/FirstMessageTest.java) builds an `Account`, writes it to bytes and reads it back. You'll learn:

* Messages are built with a builder. `Account.newBuilder()` returns a builder whose setters chain, and `build()` returns the finished message (lines 31-38). The class `Account` was generated from [`account.proto`](src/main/protobuf/accounts/v1/account.proto) during the build; you never write it yourself.
* `toByteArray()` writes the binary format. Its length always equals `getSerializedSize()` (line 52). Two short strings take 15 bytes, because each field costs one tag byte and one length byte on top of its characters (line 53). Module 5 takes those bytes apart.
* `parseFrom` reads the bytes back. The parsed message is equal to the original but is a different object, and it writes the same bytes again (lines 61-65).
* Protobuf checks the shape of the data, not its meaning. An empty IBAN is a perfectly good `string` (line 80), while the bank's own factory [`Accounts.open`](src/main/java/com/javanibble/accounts/Accounts.java) rejects an IBAN with a wrong checksum (lines 84-86). Business rules belong in your code.
* Storing bytes is a real round trip. [`AccountStore`](src/main/java/com/javanibble/accounts/AccountStore.java) keeps only `byte[]` and parses on every read, so `find` returns an equal account and `save` reports the serialized size (lines 97-99).

Overall, a protobuf message is a typed value that turns into compact bytes and back, and the schema is what gives those bytes their meaning.

### Section 2: Builders and Immutability

#### What You Will Learn

[`BuildersTest`](src/test/java/com/javanibble/module_01/section_02/BuildersTest.java) changes accounts the only way protobuf allows: by building new ones. You'll learn:

* Messages have getters only. Looking up `setOwnerName` on `Account` throws `NoSuchMethodException`, while `Account.Builder` has it (lines 31-34).
* `toBuilder()` gives you a changed copy. The renamed account has the new owner, the original keeps the old one, and every other field is copied (lines 41-45).
* `build()` takes a snapshot. Changing the builder after `build()` affects only the next message, not the one already built (lines 51-57).
* Repeated fields have their own methods. `addTags` adds one value, `addAllTags` adds several, and `getTagsList`, `getTagsCount` and `getTags(index)` read them (lines 64-70).
* `clearX()` resets a single field to its default (lines 75-80), and `mergeFrom` copies over only the fields that are set in the other message: set scalars overwrite, unset ones leave the target alone, and repeated fields are appended rather than replaced (lines 88-92).
* Because messages are immutable, an update is read, copy, save. `AccountStore.deposit` returns a new account while the one you saved stays at 0 (lines 103-105). A deposit on a blocked account throws `AccountNotActiveException` before anything is written, so the stored bytes are byte-for-byte the same (lines 114-118).

Overall, a message never changes after `build()`, and every "change" is a new message made from a builder.

### Section 3: The Generated Code

#### What You Will Learn

[`GeneratedCodeTest`](src/test/java/com/javanibble/module_01/section_03/GeneratedCodeTest.java) looks at the classes protoc generated and at the file options in [`account.proto`](src/main/protobuf/accounts/v1/account.proto) that shaped them. You'll learn:

* The proto package and the Java package are separate. `java_package` decides where the classes go (`com.javanibble.accounts.v1`), while `package` decides the schema's full name, `javanibble.accounts.v1.Account` (lines 35-36).
* `java_multiple_files = true` gives one top-level class per message and enum. Neither `Account` nor `AccountType` is nested in another class (lines 41-42).
* `java_outer_classname` names the class that holds the file descriptor. `AccountProto.getDescriptor()` describes `accounts/v1/account.proto`, and every message points back to it (lines 47-48). Module 8 is all about descriptors.
* Names follow Java conventions. `owner_name` becomes `getOwnerName()`, and every field gets a `_FIELD_NUMBER` constant such as `OWNER_NAME_FIELD_NUMBER = 3` (lines 53-55).
* Messages and builders share an interface. `AccountOrBuilder` has all the getters, so read-only code such as `idOf` (line 68) accepts either one (lines 64-65).
* All generated messages extend `GeneratedMessage` and implement `Message`, the interface that generic code uses (lines 76-77).
* Generated enums get an extra `UNRECOGNIZED` constant that is not in the schema, plus `getNumber()` and `forNumber()` to go between constants and numbers (lines 82-84). Every message also has a static `parser()`, which is what `parseFrom` uses (lines 92-93).

Overall, protoc turns each schema construct into predictable Java, and a few file options decide where it goes and what it is called.

### Section 4: Default Values

#### What You Will Learn

[`DefaultValuesTest`](src/test/java/com/javanibble/module_01/section_04/DefaultValuesTest.java) shows what you get from fields nobody set. You'll learn:

* Every field has a default. Strings are `""`, numbers are `0`, enums are their zero value, and repeated fields are empty lists (lines 30-34). That is why the zero value of each enum in the schema is an `..._UNSPECIFIED` constant.
* Getters never return `null`, not even on the default instance (lines 41-42).
* Setters reject `null` with a `NullPointerException` (lines 49-50). To "unset" a field, call `clearX()` (Section 2).
* A default is never written. A message with only defaults is 0 bytes, even if you called the setters explicitly, and it equals an empty message (lines 62-64). Module 3 shows how to tell "0" from "not set" when it matters.
* Zero bytes are a valid message. `parseFrom(new byte[0])` returns the default instance (lines 69-71), which is also what an empty `build()` gives you (lines 76-77).

Overall, protobuf replaces `null` with defaults, and it saves space by never sending them.

### Section 5: Equality and Text Format

#### What You Will Learn

[`EqualityTest`](src/test/java/com/javanibble/module_01/section_05/EqualityTest.java) compares messages. You'll learn:

* Messages are values. Two separately built accounts with the same fields are equal and have the same hash code (lines 32-33), and one different field makes them unequal (line 38).
* The order of setter calls does not matter (lines 43-46), but the order of values in a repeated field does, because it is a list (lines 51-54).
* Messages work as set elements and map keys, since they are immutable and hash by value (lines 62-65).
* A builder never equals its message. Compare built messages only (lines 72-73).

[`TextFormatTest`](src/test/java/com/javanibble/module_01/section_05/TextFormatTest.java) prints and parses the text format. You'll learn:

* `toString()` is the text format. It uses the schema's `snake_case` names, prints enums by name and a repeated field once per value (lines 34-41).
* Defaults are left out here too, so `balance_cents: 0` never shows up (lines 46-48).
* `TextFormat.printer().emittingSingleLine(true)` prints a message on one line, handy for logs (lines 53-56).
* `TextFormat.parse` reads text back into a message and accepts a list written in brackets (lines 61-69). `TextFormat.merge` reads text into an existing builder (line 76).
* The text format is for people. With all the field names it is more than twice the size of the binary form (line 85).

Overall, messages behave like records: they compare by value and print in a readable text format that can also be parsed back.

### Section 6: Reading Failures

#### What You Will Learn

[`FailureMessagesTest`](src/test/java/com/javanibble/module_01/section_06/FailureMessagesTest.java) catches the exceptions protobuf throws and checks them. You'll learn:

* Bytes that end in the middle of a field throw `InvalidProtocolBufferException`, a checked `IOException`, with the message "the input ended unexpectedly in the middle of a field" (lines 33-38).
* Bytes cut at a field boundary parse without any error. Dropping the last 5 bytes removes the whole `currency` field, and you just get `""` back (lines 44-48). The format has no checksum and no end marker.
* A tag with field number 0 is always invalid and is reported as such (lines 53-57).
* Bytes for fields the schema does not know are kept, not rejected. `{0x68, 0x05}` says "field 13 is 5", which parses into an empty account with field 13 in its unknown fields (lines 62-67). Module 6 explains why this matters.
* A typo in the text format throws `TextFormat.ParseException` naming the unknown field (lines 72-76).
* Domain exceptions carry data for assertions. `AccountNotFoundException.id()` returns the missing id, and the store is still empty afterwards (lines 83-86).

[`DeliberatelyFailingTest`](src/test/java/com/javanibble/module_01/section_06/DeliberatelyFailingTest.java) lets the same mistakes fail, so you can read the reports. Run it with the command in [Running the Module](#running-the-module). You'll learn:

* `assertEquals` on two messages prints both in text format, so a missing `balance_cents: 100` is easy to spot (line 27).
* An uncaught parsing error turns the test into an error rather than a failure, with protobuf's message as the cause (line 35). So does the `NullPointerException` from `setOwnerName(null)` (line 41).
* An enum number the schema does not define reads as `UNRECOGNIZED` (lines 46-49), not as an exception.
* Expecting a default in the text format fails, because defaults are never printed (line 55).

Overall, protobuf fails loudly on malformed bytes and `null`, but stays silent about bytes that merely mean something else, so your tests have to check the values.
