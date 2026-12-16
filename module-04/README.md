# Module 4: Well-Known Types

This module covers the well-known types that ship with protobuf: `Timestamp` and `Duration` for time, `Any` for a message whose type is decided at runtime, `Empty` for "no content", and `Struct` and `Value` for JSON-shaped data without a schema. The helper classes `Timestamps`, `Durations`, `Values` and `Structs` come from protobuf-java-util.

## Table of Contents

- [Module 4: Well-Known Types](#module-4-well-known-types)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Audit Log](#the-domain-audit-log)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Timestamp](#section-1-timestamp)
    - [Section 2: Duration](#section-2-duration)
    - [Section 3: Any and Empty](#section-3-any-and-empty)
    - [Section 4: Struct and Value](#section-4-struct-and-value)

## The Domain: Audit Log

| Class | What it is | Rules |
| --- | --- | --- |
| [`audit.proto`](src/main/protobuf/audit/v1/audit.proto) | `AuditEvent` and the detail messages `LoginSucceeded`, `LoginFailed` and `TokenIssued` | Imports the well-known types from the protobuf-java jar |
| [`AuditLog`](src/main/java/com/javanibble/audit/AuditLog.java) | Append-only in-memory log with an injected `Clock` | Packs the detail into `Any` and the context map into `Struct`; rejects a blank action and context values that are not strings, numbers, booleans or `null` |
| [`AuditDetails`](src/main/java/com/javanibble/audit/AuditDetails.java) | Describes an event's `Any` detail in one line | Checks the type with `is` before `unpack`; describes unknown types by their type URL |
| [`TimeConversions`](src/main/java/com/javanibble/audit/TimeConversions.java) | `Instant` ↔ `Timestamp`, `java.time.Duration` ↔ `Duration` | Validates every value with `checkValid`; fixes the different sign rules of negative durations |

## Test Helpers

[`TestClock`](src/test/java/com/javanibble/module_04/support/TestClock.java) is a `Clock` that starts at `2026-03-01T09:00:00Z` and only moves when a test calls `advance(duration)`.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-04` | 28 tests pass |

## Sections

### Section 1: Timestamp

#### What You Will Learn

[`TimestampTest`](src/test/java/com/javanibble/module_04/section_01/TimestampTest.java) converts between `Instant` and `Timestamp` and stamps audit events. You'll learn:

* A `Timestamp` is seconds since the Unix epoch plus nanos, in UTC, just like `Instant` (lines 41-42).
* Its text form is RFC 3339. `Timestamps.toString` always writes UTC with a `Z`, and `Timestamps.parse` accepts an offset and converts it, so `10:00+01:00` equals `09:00Z` (lines 49-50).
* The round trip through [`TimeConversions`](src/main/java/com/javanibble/audit/TimeConversions.java) keeps every nanosecond (line 57).
* The message itself accepts nonsense. A Timestamp with 1,000,000,000 nanos builds without complaint; `Timestamps.isValid` is false and the conversion throws, because it calls `checkValid` (lines 62-65; `TimeConversions` line 33).
* The valid range is the years 0001 to 9999. An `Instant` in the year 10000 is fine for `java.time` but not for protobuf (lines 70-73).
* `Timestamp` is not `Comparable`. Use `Timestamps.compare`, `Timestamps.comparator()` for sorting, and `Timestamps.between` for the gap (lines 81-84).
* An injected clock makes time testable. [`AuditLog`](src/main/java/com/javanibble/audit/AuditLog.java) stamps each event with its clock, so the test can assert `09:00:00Z` and, five minutes later, `09:05:00Z` (lines 92-98), and `between` filters by time with `Timestamps.compare` (line 111; `AuditLog` lines 70-71).

Overall, a `Timestamp` is a UTC instant in a message; use `Timestamps` to format, compare and validate it, and `Instant` everywhere else.

### Section 2: Duration

#### What You Will Learn

[`DurationTest`](src/test/java/com/javanibble/module_04/section_02/DurationTest.java) works with lengths of time. You'll learn:

* A `Duration` is seconds plus nanos, and its text form is seconds with an `s`: 1,500 ms is `"1.500s"` (lines 39-41).
* `Durations.parse` reads that form, and a day is exactly 86,400 seconds, because a `Duration` knows no calendar (lines 46-47).
* Both parts of a negative duration are negative: -1.5 s is `-1` and `-500000000` (lines 54-55).
* `java.time.Duration` stores the same value as `-2` seconds plus `500000000` nanos (lines 62-63). [`TimeConversions.toProtoDuration`](src/main/java/com/javanibble/audit/TimeConversions.java) moves one second across to fix the sign (line 44 there), and the conversion works both ways (lines 64-65).
* Mixed signs are invalid, but only `Durations.isValid` and `checkValid` notice (lines 70-74).
* Time arithmetic works across the two types: `Timestamps.add` puts one hour on a timestamp (lines 81-83).
* Durations sit inside other messages too. The event's latency prints as `"0.042s"`, and [`AuditDetails`](src/main/java/com/javanibble/audit/AuditDetails.java) prints the token's `expires_in` as `3600s` (lines 97-98).

Overall, a `Duration` is a signed, calendar-free length of time, and it needs care where its sign rules differ from `java.time`.

### Section 3: Any and Empty

#### What You Will Learn

[`AnyAndEmptyTest`](src/test/java/com/javanibble/module_04/section_03/AnyAndEmptyTest.java) packs detail messages into the `detail` field of an audit event. You'll learn:

* `Any.pack` stores two things: a type URL built from the message's full name, and the message's bytes (lines 42-43).
* The reader checks before it unpacks. `is` compares the type, and `unpack` parses the bytes as that type (lines 50-52).
* Unpacking as the wrong type throws `InvalidProtocolBufferException` with "Type of the Any message does not match the given class." (lines 59-61).
* The URL prefix can be your own, as in `types.javanibble.com/...`; `is` looks only at the type name after the last slash (lines 68-69).
* A reader dispatches on the type. [`AuditDetails`](src/main/java/com/javanibble/audit/AuditDetails.java) tries each known type in turn (lines 28-42 there) and describes a passkey login, a failed login and an `Empty` detail (lines 81-83).
* An unknown type is described, not rejected, so a newer writer cannot break this reader (line 92; `AuditDetails` line 46).
* `Empty` is a message with no fields and costs 0 bytes, but packing it into an `Any` costs 43, almost all of it the type URL (lines 97-98). Module 7.4 shows how `Any` looks in JSON, and Module 10.2 builds an event envelope on it.

Overall, `Any` carries a message together with the name of its type, which makes it flexible but leaves type checking to the reader at runtime.

### Section 4: Struct and Value

#### What You Will Learn

[`StructTest`](src/test/java/com/javanibble/module_04/section_04/StructTest.java) stores an audit event's free-form context. You'll learn:

* A `Struct` is a map of names to `Value`s. The log turns a Java map into one, and the test reads the strings, booleans and numbers back (lines 40-46). Every number becomes a `double`, so the attempt count `3` comes back as `3.0` (line 46; `AuditLog` line 81).
* A `Value` is a oneof over null, number, string, bool, struct and list, and an empty `Value` has no kind at all (lines 51-54).
* `null` is a value of its own, `NULL_VALUE` (lines 63-65; `AuditLog` line 78).
* `Structs.of` and `Values.of` build nested structs and lists in a line (lines 69-76).
* Doubles can't hold every `long`. `2^53 + 1` comes back as `2^53` (lines 82-86), so send large ids as strings, just as in JSON.
* Values that don't fit are rejected before anything is stored. An `Instant` in the context throws, and the log stays empty (lines 94-98).

Overall, `Struct` gives you JSON-like data inside protobuf, without a schema and with JSON's limits, so use it for context you pass along rather than data you compute with.
