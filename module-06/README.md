# Module 6: Schema Evolution

This module covers changing a schema while old and new code keep talking to each other: adding fields, keeping unknown fields, removing and reserving fields, type changes that keep the wire format, adding enum values, and the changes that silently break data. Two versions of one schema live side by side, so every test can write with one version and read with the other.

## Table of Contents

- [Module 6: Schema Evolution](#module-6-schema-evolution)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Customers v1 and v2](#the-domain-customers-v1-and-v2)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Adding Fields](#section-1-adding-fields)
    - [Section 2: Unknown Fields](#section-2-unknown-fields)
    - [Section 3: Removing and Reserving Fields](#section-3-removing-and-reserving-fields)
    - [Section 4: Compatible Type Changes](#section-4-compatible-type-changes)
    - [Section 5: Evolving Enums](#section-5-evolving-enums)
    - [Section 6: Breaking Changes](#section-6-breaking-changes)

## The Domain: Customers v1 and v2

| Class | What it is | Rules |
| --- | --- | --- |
| [`v1/customer.proto`](src/main/protobuf/customers/v1/customer.proto) | The old `Customer` schema, Java package `com.javanibble.customers.v1` | Each field is commented with what v2 does to it |
| [`v2/customer.proto`](src/main/protobuf/customers/v2/customer.proto) | The new `Customer` schema, Java package `com.javanibble.customers.v2` | Renames, widens, retypes, removes and adds fields; adds an enum value and a oneof |
| [`CustomerArchive`](src/main/java/com/javanibble/customers/CustomerArchive.java) | Stores raw bytes from any version; reads and updates with the caller's schema | Either keeps or discards unknown fields on update |
| [`SchemaDiff`](src/main/java/com/javanibble/customers/SchemaDiff.java) | Compares two descriptors number by number | Flags type changes outside a compatible group, and removed fields whose number is not reserved |

In a real project v1 and v2 are one file at two points in time. Their proto packages differ here, which doesn't matter on the wire: only field numbers and wire types travel (Module 5.1).

## Test Helpers

[`SampleCustomers`](src/test/java/com/javanibble/module_06/support/SampleCustomers.java) builds Anna twice: `v1Anna()` with every v1 field set, and `v2Anna()` with the new `preferred_language` and `address`.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-06` | 29 tests pass |

## Sections

### Section 1: Adding Fields

#### What You Will Learn

[`AddingFieldsTest`](src/test/java/com/javanibble/module_06/section_01/AddingFieldsTest.java) moves Anna between versions. You'll learn:

* New code reads old data (backward compatibility). Fields added in v2 simply have their defaults, such as an empty language and no address (lines 28-30).
* Old code reads new data (forward compatibility). v1 parses v2 bytes without an error, and fields with unchanged numbers arrive, even though v2 renamed `full_name` (lines 37-41).
* Old code doesn't see the new fields, but it doesn't drop them either: the two are kept aside as unknown fields (lines 48-49).

Overall, adding a field with a fresh number is always safe, in both directions, whichever side is deployed first.

### Section 2: Unknown Fields

#### What You Will Learn

[`UnknownFieldsTest`](src/test/java/com/javanibble/module_06/section_02/UnknownFieldsTest.java) follows v2 data through v1 code and [`CustomerArchive`](src/main/java/com/javanibble/customers/CustomerArchive.java). It builds on the unknown field you met in Module 1.6. You'll learn:

* Unknown fields are kept by number, with their raw value. Field 10 still holds the bytes of `"nl"` (lines 36-37).
* Unknown fields are written out again. When the old application changes the loyalty points and saves, the new application still finds the language and address (lines 43-51).
* A `DiscardUnknownFieldsParser` throws them away (`CustomerArchive` line 52), and the same update then erases the v2 data for good (lines 57-63).
* You can clear unknown fields on purpose with an empty `UnknownFieldSet`, which also makes the message smaller (lines 72-73).
* Unknown fields count for `equals`. Two messages with the same known fields are unequal if their unknown fields differ (lines 81-82).
* The text format prints them by number, as `10: "nl"` (line 89).

Overall, unknown fields are what make forward compatibility work, so any code that reads, changes and writes back must keep them.

### Section 3: Removing and Reserving Fields

#### What You Will Learn

[`ReservedFieldsTest`](src/test/java/com/javanibble/module_06/section_03/ReservedFieldsTest.java) looks at the removed `fax_number`. You'll learn:

* `reserved` is recorded in the descriptor, for both the number 7 and the name `fax_number`, and no field uses number 7 any more (lines 31-33). protoc rejects a schema that tries to use them again.
* The removed field is gone from the generated code, so `getFaxNumber` no longer exists (line 38).
* Old data that still has a fax number parses fine; the value becomes unknown field 7 (lines 45-46).
* Forgetting `reserved` leaves the number free. `nickname` (15) was removed without it (line 53), and Section 6 shows `SchemaDiff` catching that.

Overall, removing a field is safe, but only reserving its number and name stops a later change from giving them a new meaning.

### Section 4: Compatible Type Changes

#### What You Will Learn

[`CompatibleTypeChangesTest`](src/test/java/com/javanibble/module_06/section_04/CompatibleTypeChangesTest.java) checks the type changes from the language guide that keep the wire format. You'll learn:

* `int32` to `int64` is lossless for the new reader (line 40), but an old `int32` reader truncates large values: 5,000,000,000 becomes 705,032,704, exactly like a Java cast (line 47).
* `int32` to `uint32` keeps the bytes but changes the meaning of negatives: -1 becomes 4,294,967,295 (lines 54-55). Module 2.1 showed how Java shows unsigned values.
* Singular to repeated works for strings, bytes and messages. The new reader gets a one-element list, and an old reader of two emails keeps the last one (lines 60-63), the "last one wins" rule of Module 5.6.
* `string` to `bytes` is compatible (line 68), but bytes that are not valid UTF-8 make the old string reader throw (line 75).
* Moving a field into a new oneof is safe: old data shows up as the `PHONE` case (lines 82-83).

Overall, a compatible change means the bytes still parse, not that every value means the same, so check the real range of your data.

### Section 5: Evolving Enums

#### What You Will Learn

[`EnumEvolutionTest`](src/test/java/com/javanibble/module_06/section_05/EnumEvolutionTest.java) adds `SEGMENT_BUSINESS` in v2. You'll learn:

* An old reader sees the new value as `UNRECOGNIZED`, with the number 3 still available (lines 31-32), as in Module 2.3.
* proto3 enums are open, so the number survives a read, change and write by old code, and the new application reads `SEGMENT_BUSINESS` again (lines 38-43).
* Old values read the same in new code (line 50).

Overall, adding enum values is safe as long as readers handle `UNRECOGNIZED`, and the zero value keeps meaning "unspecified".

### Section 6: Breaking Changes

#### What You Will Learn

[`BreakingChangesTest`](src/test/java/com/javanibble/module_06/section_06/BreakingChangesTest.java) shows changes that corrupt data without an error, and finds them with [`SchemaDiff`](src/main/java/com/javanibble/customers/SchemaDiff.java). You'll learn:

* `int32` to `sint32` keeps the wire type but changes the encoding, so v1's risk score of 10 is read by v2 as 5 (lines 32-34). ZigZag is explained in Module 5.2.
* `string` to `int64` changes the wire type, so v2 never sees v1's legacy code: it reads 0 and parks the bytes as an unknown field (lines 39-42).
* A rename is safe for binary data but breaks the text format, which still says `full_name` (lines 49-51). JSON breaks the same way (Module 7).
* `SchemaDiff` lists every change between the two descriptors, with whether it is wire-safe (lines 59-73). It uses groups of compatible types from the language guide (`SchemaDiff` line 30) and checks `isReservedNumber` for removed fields (line 47 there).
* Filtered down, only three changes break: the `sint32` change, the `int64` change and the unreserved `nickname` (line 82). Nothing changes between a schema and itself (line 87).

Overall, the dangerous schema changes don't throw, they return wrong values, so compare schemas in the build before they reach production.
