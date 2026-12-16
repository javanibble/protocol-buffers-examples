# Module 9: Proto2 and Editions

This module covers the syntaxes around proto3. You meet proto2's required fields, custom defaults, closed enums and extensions in the schema of an older core-banking system. Then the same ledger entry moves to Edition 2023, where each of those behaviours becomes a feature, and on to Edition 2024's new Java defaults and symbol visibility. The last section compares migrating to Editions with migrating to proto3.

## Table of Contents

- [Module 9: Proto2 and Editions](#module-9-proto2-and-editions)
  - [Table of Contents](#table-of-contents)
  - [The Domain: A Bank Ledger](#the-domain-a-bank-ledger)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: proto2 Syntax](#section-1-proto2-syntax)
    - [Section 2: Extensions](#section-2-extensions)
    - [Section 3: Edition 2023](#section-3-edition-2023)
    - [Section 4: Edition 2024](#section-4-edition-2024)
    - [Section 5: Migrating to Editions](#section-5-migrating-to-editions)

## The Domain: A Bank Ledger

| Class | What it is | Rules |
| --- | --- | --- |
| [`proto2/entry.proto`](src/main/protobuf/ledger/proto2/entry.proto) | The proto2 `LedgerEntry` and the closed enum `EntrySide` | `id` and `amount_cents` are `required`; `currency` defaults to `"EUR"`, `side` to `DEBIT`; numbers 100-199 are for extensions |
| [`proto2/regulatory.proto`](src/main/protobuf/ledger/proto2/regulatory.proto) | Extensions from the compliance team: `tax_code`, `sanction_checks` and the message-scoped `ComplianceCheck.compliance` | Only readable with an `ExtensionRegistry` |
| [`editions/entry.proto`](src/main/protobuf/ledger/editions/entry.proto) | The same entry in Edition 2023, plus a new open enum field `channel` | Features keep every proto2 behaviour: `LEGACY_REQUIRED`, `CLOSED`, `EXPANDED` |
| [`editions/journal.proto`](src/main/protobuf/ledger/editions/journal.proto) | `Journal`, `JournalCheckpoint` and `JournalSnapshot` in Edition 2024 | `import option`, `export` / `local`, and `nest_in_file_class` on one message |
| [`proto3/entry.proto`](src/main/protobuf/ledger/proto3/entry.proto) | The same entry in proto3 | No required fields, no custom defaults, open enums, packed `codes` |
| [`LedgerCodec`](src/main/java/com/javanibble/ledger/LedgerCodec.java) | Parses ledger bytes with every regulatory extension | Missing required fields become `IncompleteEntryException` with the field names |
| [`LedgerMigration`](src/main/java/com/javanibble/ledger/LedgerMigration.java) | Converts an entry from one schema version to another through its bytes | Uses `LedgerCodec`, so required fields are checked on the way in |
| [`FieldFeatures`](src/main/java/com/javanibble/ledger/FieldFeatures.java) and [`FeatureReport`](src/main/java/com/javanibble/ledger/FeatureReport.java) | The resolved behaviour of each field, and the differences between two versions of a message | Compares `required`, presence, packing and closed enums |

## Test Helpers

[`SampleEntries`](src/test/java/com/javanibble/module_09/support/SampleEntries.java) gives two proto2 entries: `minimal()` with only the required fields, and `salary()` with every field set, including codes 10, 20 and 30.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-09` | 36 tests pass |
| Run one section | `mvn test -pl module-09 -Dtest='com/javanibble/module_09/section_05/*'` | 7 tests pass |

## Sections

### Section 1: proto2 Syntax

#### What You Will Learn

[`Proto2SyntaxTest`](src/test/java/com/javanibble/module_09/section_01/Proto2SyntaxTest.java) works with the proto2 `LedgerEntry`. You'll learn:

* Required fields are checked when you build. `build()` throws `UninitializedMessageException` and names every missing field (lines 37-39).
* `buildPartial()` skips the check. The message then reports `isInitialized()` as `false`, and `findInitializationErrors()` lists what is missing (lines 46-47).
* Parsers check required fields too. `parseFrom` throws `InvalidProtocolBufferException` for bytes without `amount_cents` (lines 54-55). [`LedgerCodec`](src/main/java/com/javanibble/ledger/LedgerCodec.java) parses partially and then checks (lines 38-39), so its `IncompleteEntryException` can list the missing fields (lines 57-58).
* proto2 fields can have their own default. `getCurrency()` returns `"EUR"` while `hasCurrency()` is `false`, and `getSide()` returns `DEBIT`, not the zero value (lines 65-68).
* Every singular field has presence. A `batch` set to 0 counts as set and is written to the wire (lines 75-76), which proto3 only does for `optional` fields (Module 3.2).
* proto2 enums are closed. An unknown side, 7, is not stored in the field: `getSide()` returns the default and the 7 waits in the unknown fields, which are written back out (lines 85-88).
* Repeated scalars are not packed. Each code gets its own tag, `0x38` (lines 95-96), unlike proto3's packed form from Module 5.3.

Overall, proto2 checks more for you than proto3, but its `required` fields make a schema hard to change later.

### Section 2: Extensions

#### What You Will Learn

[`ExtensionsTest`](src/test/java/com/javanibble/module_09/section_02/ExtensionsTest.java) adds the compliance team's fields from `regulatory.proto` to a `LedgerEntry`, and builds on Section 1. You'll learn:

* Extensions are fields that another file adds. `LedgerEntry` sets numbers 100-199 aside, and you reach the extensions through `hasExtension` and `getExtension` instead of generated getters (lines 40-42).
* Repeated extensions have a count and an index (lines 52-53).
* An extension can be a message, and one declared inside a message is scoped to it. You refer to it as `ComplianceCheck.compliance` (line 62).
* A parser without an `ExtensionRegistry` doesn't see extensions. The tax code then lands in the unknown fields as field 100, and it is still written back out unchanged (lines 69-71).
* `LedgerCodec` carries a registry with every regulatory extension (`LedgerCodec` lines 53-54), so it reads them back (lines 78-79). This is the same trap that Module 8.5 showed for custom options.
* An extension is a `FieldDescriptor` like any other. It knows its number and the message it extends, and the message knows which numbers are open to extensions (lines 86-90).
* Text format prints extensions in brackets, using their full name (line 97).

Overall, extensions let other teams add fields without editing your file, as long as every reader registers them.

### Section 3: Edition 2023

#### What You Will Learn

[`Edition2023Test`](src/test/java/com/javanibble/module_09/section_03/Edition2023Test.java) uses the ledger entry rewritten in Edition 2023, where each proto2 behaviour from Section 1 is kept with a feature. You'll learn:

* `field_presence = LEGACY_REQUIRED` is proto2's `required` under a new name. `build()` fails with the same message (lines 39-41).
* Explicit presence is the default in Edition 2023. Every singular field has a `has` method without the `optional` keyword, and `[default = ...]` still works (lines 48-50).
* `field_presence = IMPLICIT` gives back proto3 behaviour for one field. `channel` has no `hasChannel` method, and its zero value is not written (lines 57-58).
* `enum_type` decides what happens to an unknown number. The `CLOSED` side moves 7 to the unknown fields (lines 67-68), while the open `channel` keeps it as `UNRECOGNIZED` with value 7 (lines 69-70).
* `repeated_field_encoding = EXPANDED` keeps one tag per value, the same bytes as proto2 (line 77).
* Features resolve to plain descriptor answers. [`FieldFeatures`](src/main/java/com/javanibble/ledger/FieldFeatures.java) reads them with `isRequired`, `hasPresence`, `isPacked` and `isClosed` (`FieldFeatures` lines 20-21), as in lines 84-87.
* The file records its edition. Its `syntax` is `"editions"` (lines 92-93).

Overall, Editions replace the choice of syntax with a set of features, each with a default you override only where you need to.

### Section 4: Edition 2024

#### What You Will Learn

[`Edition2024Test`](src/test/java/com/javanibble/module_09/section_04/Edition2024Test.java) uses `journal.proto`, written in Edition 2024. You'll learn:

* Each top-level message gets its own Java class by default. `Journal` is not nested in an outer class (lines 37-38), and `java_multiple_files` is no longer allowed in Edition 2024.
* `features.(pb.java).nest_in_file_class = YES` brings back the old layout for one message. `JournalSnapshot` is nested in `JournalProto` (line 43).
* Nested messages are still nested classes, such as `Journal.Posting` (line 48).
* `import option` loads a file only for its options. `java_features.proto` is listed as an option dependency, not as a regular one, so nothing is loaded at runtime (lines 53-55).
* `export` and `local` set which messages other `.proto` files may use, and the choice is recorded in the descriptor (lines 62-65). Edition 2024 exports top-level messages and keeps nested ones local unless they are marked `export`, which is why `Posting` and `Cursor` differ.
* Visibility is checked by protoc only, not by Java. The `local` `JournalCheckpoint` is still a public Java class (lines 70-72).
* Messages work as before. The file reports `EDITION_2024`, and a journal survives a round trip (lines 77-91).

Overall, Edition 2024 changes how Java code is laid out and which messages a file shares, but not how messages behave.

### Section 5: Migrating to Editions

#### What You Will Learn

[`MigrationTest`](src/test/java/com/javanibble/module_09/section_05/MigrationTest.java) moves proto2 entries to Edition 2023 and to proto3 with [`LedgerMigration`](src/main/java/com/javanibble/ledger/LedgerMigration.java), and compares the schemas with [`FeatureReport`](src/main/java/com/javanibble/ledger/FeatureReport.java). It builds on Sections 1 and 3. You'll learn:

* Two schema versions only need to agree on the wire. `LedgerMigration` converts through bytes (`LedgerMigration` line 23), and the Editions entry writes the proto2 bytes back byte for byte (lines 40-43).
* A careful migration to Editions changes no behaviour. `FeatureReport` compares the resolved features field by field (`FeatureReport` lines 45-52) and finds only the new `channel` field (line 48).
* proto3 changes a lot. The report lists two lost `required` fields, five lost presence bits, an enum that became open and a repeated field that became packed (lines 54-65).
* Custom defaults live in the schema, not in the bytes. Read as proto3, the minimal entry has an empty currency instead of `"EUR"` and side `SIDE_UNKNOWN` instead of `DEBIT` (lines 72-74).
* Parsers accept both packed and unpacked repeated fields. proto3 packs `codes`, so its bytes differ in size, but proto2 reads them back to an equal entry (lines 81-82).
* proto3 can't enforce required fields. It writes an entry without `id` or `amount_cents`, and only the proto2 reader catches it (lines 87-91).
* Extensions travel as unknown fields. The Editions type doesn't know `tax_code`, but it keeps field 100, so the value is still there after the trip back (lines 101-102).

Overall, moving proto2 to Editions can keep every behaviour; moving it to proto3 changes behaviour that the bytes alone don't show.
