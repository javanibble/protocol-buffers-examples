# Module 7: JSON Mapping

This module covers the proto3 JSON mapping with `JsonFormat` from protobuf-java-util: how each field type is written, the printer's options, how lenient and how strict the parser is, the JSON forms of the well-known types, `json_name` and oneofs, and the surprises that trip up anyone who expects a hand-written REST API.

## Table of Contents

- [Module 7: JSON Mapping](#module-7-json-mapping)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Open Banking Consents](#the-domain-open-banking-consents)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Printing JSON](#section-1-printing-json)
    - [Section 2: Printer Options](#section-2-printer-options)
    - [Section 3: Parsing JSON](#section-3-parsing-json)
    - [Section 4: Well-Known Types in JSON](#section-4-well-known-types-in-json)
    - [Section 5: Field Names and Oneofs](#section-5-field-names-and-oneofs)
    - [Section 6: JSON Failures](#section-6-json-failures)

## The Domain: Open Banking Consents

| Class | What it is | Rules |
| --- | --- | --- |
| [`consent.proto`](src/main/protobuf/consents/v1/consent.proto) | `Consent`, `ConsentRevoked`, `ConsentEvent` (with an `Any` payload), `ConsentStatus`, `Permission` | Fields chosen to cover every JSON mapping rule; `tpp_name` has `json_name = "thirdPartyName"` |
| [`ConsentJson`](src/main/java/com/javanibble/consents/ConsentJson.java) | The JSON codec towards third-party providers: one-line output and a `TypeRegistry` for `Any` | `strict()` rejects unknown fields, `lenient()` skips them; parse errors become `InvalidConsentJsonException` |

## Test Helpers

[`SampleConsents`](src/test/java/com/javanibble/module_07/support/SampleConsents.java) gives `minimal()` (id, status and one permission) and `authorised()` (a full consent for the "fintech-app" client).

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-07` | 33 tests pass |
| Run the deliberately failing tests | `mvn test -pl module-07 -Dtest=JsonFailuresDemoTest -DexcludedGroups=none` | 5 tests fail on purpose (3 failures, 2 errors), and Maven reports `BUILD FAILURE` |

## Sections

### Section 1: Printing JSON

#### What You Will Learn

[`JsonPrinterTest`](src/test/java/com/javanibble/module_07/section_01/JsonPrinterTest.java) prints consents with `JsonFormat.printer()` and with [`ConsentJson`](src/main/java/com/javanibble/consents/ConsentJson.java). You'll learn:

* The default printer writes indented JSON with lowerCamelCase keys, enums by name, a timestamp in RFC 3339, a duration in seconds, Base64 for bytes and an object for a map (lines 28-46).
* `int64` is a JSON string, `"50000"`, while `int32` is a number (lines 53-55). JavaScript numbers are doubles, which can't hold every 64-bit value (Module 4.4 showed the same limit in `Struct`).
* Fields without presence that hold their default are left out of JSON too (lines 62-63), as they are in binary (Module 1.4).
* Keys follow the field numbers, not the order the setters ran in (lines 70-72).
* The codec prints on one line, because its printer uses `omittingInsignificantWhitespace()` (line 79; `ConsentJson` line 36).

Overall, proto3 JSON is a fixed, documented mapping of every field type, and a few of its choices (string `int64`, missing defaults) are deliberate.

### Section 2: Printer Options

#### What You Will Learn

[`PrinterOptionsTest`](src/test/java/com/javanibble/module_07/section_02/PrinterOptionsTest.java) tries each printer option. You'll learn:

* `alwaysPrintFieldsWithNoPresence()` writes defaults such as `""`, `"0"` and `{}` (lines 32-34), but still leaves out unset message fields and `optional` fields, because those have presence (lines 35-36).
* `preservingProtoFieldNames()` keeps `snake_case`, and `printingEnumsAsInts()` writes enum numbers (lines 41-47).
* Map keys come out in insertion order unless you add `sortingMapKeys()` (lines 55-56), which makes the output stable for snapshots and signatures.
* Every option returns a new printer and leaves the original unchanged (lines 61-66), so a configured printer can be built once and shared.

Overall, the printer options let one schema serve different JSON styles, but the style you pick becomes part of your API.

### Section 3: Parsing JSON

#### What You Will Learn

[`JsonParserTest`](src/test/java/com/javanibble/module_07/section_03/JsonParserTest.java) parses JSON with `JsonFormat.parser()` and with the codec. You'll learn:

* Printing and parsing round-trip exactly (line 35).
* The parser accepts both the lowerCamelCase and the proto name of a field (lines 43-46).
* Values are read flexibly: an enum by number, a mix of names and numbers in an array, and an `int64` as a bare number (lines 51-58).
* `null` means "the default", so a JSON object of nulls is the default message (lines 63-65).
* Unknown fields are an error by default, with the field and message named (lines 70-73). `ignoringUnknownFields()` skips them (line 78; `ConsentJson` line 47), and it skips unknown enum names too: the status stays at its default and the unknown permission is dropped from the list (lines 85-90).
* Wrong values are rejected, such as `"12.5"` for an `int64` (lines 95-98).
* `merge` fills fields that are not set yet (lines 105-108), but unlike `mergeFrom` it refuses to overwrite a field that already has a value (lines 115-119).

Overall, the parser is flexible about how values are written but strict about which fields exist, unless you tell it to ignore unknown ones.

### Section 4: Well-Known Types in JSON

#### What You Will Learn

[`WellKnownTypesJsonTest`](src/test/java/com/javanibble/module_07/section_04/WellKnownTypesJsonTest.java) prints the well-known types from Module 4. You'll learn:

* `Timestamp` is an RFC 3339 string and `Duration` is seconds with an `s` (lines 41-45).
* A `FieldMask` is one string of lowerCamelCase paths (lines 50-54), as Module 3.5 showed with `toJsonString`.
* A wrapper is printed as its plain value, even `0`, because a wrapper field has presence (lines 61-62).
* A `Struct` is plain JSON (line 71), and `Empty` is `{}` (line 76).
* An `Any` becomes an object with an `"@type"` key next to the fields of the packed message (lines 86-88).
* Printing an `Any` needs to know its type. Without a `TypeRegistry` the printer throws "Cannot find type for url" (lines 95-97). The codec registers its payload types (`ConsentJson` lines 27-30), so it can print and parse them back (lines 104-106).

Overall, the well-known types have natural JSON forms, and `Any` is the one that needs extra setup: a registry of the types it may hold.

### Section 5: Field Names and Oneofs

#### What You Will Learn

[`JsonNamesTest`](src/test/java/com/javanibble/module_07/section_05/JsonNamesTest.java) looks at `json_name` and oneofs in JSON. You'll learn:

* Every field has a JSON name in its descriptor. It is generated from the proto name, unless `json_name` sets it, as for `thirdPartyName` (lines 34-35).
* The printer uses the JSON name (lines 40-41). The parser accepts the JSON name and the proto name, but not `tppName`, the camelCase name it replaced (lines 48-50).
* `preservingProtoFieldNames()` ignores `json_name` and prints `tpp_name` (lines 55-58).
* Only the oneof member that is set is printed, even when it is `false` (line 63). Two members in one JSON object is an error naming both fields (lines 68-71).

Overall, `json_name` decouples the JSON key from the proto name, and oneofs keep their "only one" rule in JSON too.

### Section 6: JSON Failures

#### What You Will Learn

[`JsonFailuresDemoTest`](src/test/java/com/javanibble/module_07/section_06/JsonFailuresDemoTest.java) fails on purpose. Run it with the command in [Running the Module](#running-the-module). You'll learn:

* Expecting an `int64` as a number fails: the output has `"50000"` (line 29; Section 1).
* Expecting `snake_case` keys fails without `preservingProtoFieldNames()` (line 35; Section 2).
* Expecting a default such as `"frequencyPerDay":0` fails, because defaults are left out (lines 41-42; Section 1).
* An unknown field makes the strict codec throw, naming the field (line 48; Section 3).
* Printing an `Any` without a registry throws "Cannot find type for url" (line 56; Section 4).

Overall, proto3 JSON is precise but not what a hand-written REST API usually looks like, so test the exact JSON your clients will see.
