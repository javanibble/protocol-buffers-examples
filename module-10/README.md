# Module 10: Production Patterns

This module covers the patterns for running protobuf in real services. Generated classes stay at the edge and are mapped to domain records, with validation at the boundary. Events travel in one envelope with an `Any` payload and are routed by type. Untrusted bytes are parsed with limits that fit your messages, and a small linter checks schemas against house rules from their descriptors.

## Table of Contents

- [Module 10: Production Patterns](#module-10-production-patterns)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Payment Events](#the-domain-payment-events)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Domain Mapping](#section-1-domain-mapping)
    - [Section 2: Event Envelopes](#section-2-event-envelopes)
    - [Section 3: Parser Limits](#section-3-parser-limits)
    - [Section 4: Schema Rules](#section-4-schema-rules)

## The Domain: Payment Events

| Class | What it is | Rules |
| --- | --- | --- |
| [`events.proto`](src/main/protobuf/events/v1/events.proto) | `EventEnvelope` (with an `Any` payload), the events `PaymentInitiated`, `PaymentSettled` and `AccountClosed`, the recursive `FraudRule`, and `Priority` | Follows every rule that `SchemaLinter` checks |
| [`customer.proto`](src/main/protobuf/legacy/customer.proto) | An old customer schema | Breaks the house rules on purpose; protoc accepts it |
| [`PaymentInitiation`](src/main/java/com/javanibble/events/PaymentInitiation.java) | The domain record for a payment, with no protobuf types | Amount must be positive; debtor and creditor must differ |
| [`PaymentMapper`](src/main/java/com/javanibble/events/PaymentMapper.java) | Maps the record to `PaymentInitiated` and back | Incoming messages are validated; every violation is reported in one `InvalidEventException` |
| [`EventEnvelopes`](src/main/java/com/javanibble/events/EventEnvelopes.java) | Wraps events in an envelope and writes envelopes as JSON | JSON uses a `TypeRegistry` with every event type |
| [`EventRouter`](src/main/java/com/javanibble/events/EventRouter.java) | Sends each payload to the handler for its type | Events without a handler go to the dead letters |
| [`SafeParser`](src/main/java/com/javanibble/events/SafeParser.java) and [`ParseLimits`](src/main/java/com/javanibble/events/ParseLimits.java) | Parses untrusted bytes with a size limit and a nesting limit | Defaults: 1 MiB and 32 levels |
| [`SchemaLinter`](src/main/java/com/javanibble/events/SchemaLinter.java) | Checks a `FileDescriptor` against five naming rules | Returns a `Violation` per broken rule and element |

## Test Helpers

[`SampleEvents`](src/test/java/com/javanibble/module_10/support/SampleEvents.java) gives `payment()` (P-1, 125.00 EUR from a Dutch to a German IBAN), `envelope(payload)` (event "evt-1" from "payments-service" at a fixed time, `NOW`) and `nestedRule(levels)` (a `FraudRule` with the given number of levels below it).

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-10` | 26 tests pass |
| Run one section | `mvn test -pl module-10 -Dtest='com/javanibble/module_10/section_03/*'` | 7 tests pass |

## Sections

### Section 1: Domain Mapping

#### What You Will Learn

[`DomainMappingTest`](src/test/java/com/javanibble/module_10/section_01/DomainMappingTest.java) maps between the [`PaymentInitiation`](src/main/java/com/javanibble/events/PaymentInitiation.java) record and the generated `PaymentInitiated` message with [`PaymentMapper`](src/main/java/com/javanibble/events/PaymentMapper.java). You'll learn:

* Outgoing mapping is simple, because a valid record always makes a valid message. The `Currency` travels as its ISO code (lines 37-39), and a round trip gives back an equal record (line 46).
* A proto3 message accepts anything, so incoming messages must be validated. An empty message parses fine but breaks every rule, and the mapper reports all five problems at once (lines 51-59; `PaymentMapper` lines 37-54).
* Proto3 defaults mean "not sent". The mapper reads `""` and `0` as missing values (`PaymentMapper` lines 37 and 49), because a payment of 0 cents or with no id is never what the sender meant (Module 1.4).
* Values that aren't from protobuf need their own check. An unknown currency code becomes a violation instead of an `IllegalArgumentException` from `Currency.getInstance` (line 68; `PaymentMapper` lines 62-64).
* Rules can span fields. A payment to the debtor's own IBAN is rejected (lines 74-79).
* The record guards its own rules as well, so no invalid value exists anywhere in the domain (lines 84-87; `PaymentInitiation` lines 20-24).
* The domain type has no protobuf in it. Its components are plain Java types (lines 97-98), so a schema change stops at the mapper.

Overall, generated classes describe the wire, not the domain; map them once at the edge and validate there.

### Section 2: Event Envelopes

#### What You Will Learn

[`EventEnvelopeTest`](src/test/java/com/javanibble/module_10/section_02/EventEnvelopeTest.java) wraps events with [`EventEnvelopes`](src/main/java/com/javanibble/events/EventEnvelopes.java) and routes them with [`EventRouter`](src/main/java/com/javanibble/events/EventRouter.java), building on `Any` from Module 4.3. You'll learn:

* One envelope fits every event. It holds the source, the time and the payload, packed into an `Any` whose type URL names the event (lines 45-48; `EventEnvelopes` line 47).
* `Any.is` checks the type without parsing, and `unpack` only works with the right class. Any other class throws `InvalidProtocolBufferException` (lines 53-58).
* Routing by type needs no `if` chain. The router asks each registered type `is(...)` and unpacks only the match (lines 64-70; `EventRouter` lines 39-40).
* Events without a handler are kept, not dropped. They go to the dead letters, where someone can find them (lines 75-78; `EventRouter` line 44).
* An envelope can be passed on without the payload's class. Parsed alone, the payload stays as bytes until someone unpacks it (lines 85-86).
* Binary needs no registry, but JSON does. The default printer fails with "Cannot find type for url" (lines 91-92), while `EventEnvelopes` uses a `TypeRegistry` with every event (`EventEnvelopes` lines 29-35) and prints the `@type` and the payload's fields (lines 95-96). A JSON round trip gives back the same envelope (line 101).

Overall, an envelope with an `Any` lets one pipeline carry every event, as long as JSON readers and writers know all the types.

### Section 3: Parser Limits

#### What You Will Learn

[`ParserLimitsTest`](src/test/java/com/javanibble/module_10/section_03/ParserLimitsTest.java) parses deep and large messages with plain parsers and with [`SafeParser`](src/main/java/com/javanibble/events/SafeParser.java). You'll learn:

* Every parser stops at 100 levels of nesting. A rule with 100 levels below it parses, but 101 levels fail with "too many levels of nesting", even though building and writing them worked (lines 41-45).
* `setRecursionLimit` on a `CodedInputStream` lowers that limit (lines 49-54). `SafeParser` sets it from `ParseLimits` (`SafeParser` lines 30 and 38), as lines 61-63 show with a limit of 5.
* `setSizeLimit` is ignored for byte arrays. With a limit of 100, a 1003-byte array still parses (line 72), so `SafeParser` checks the array length itself (`SafeParser` lines 25-27), as lines 74-76 show.
* For streams the size limit works. Reading past 100 bytes fails with "Protocol message was too large" (lines 83-85; `SafeParser` line 37).
* A length that points past the end fails cleanly. Bytes that claim a 2 GiB string end in "the input ended unexpectedly", without protobuf allocating that much (lines 90-93).
* Empty input is a valid message. Zero bytes parse into the default instance without any error, and only the domain checks from Section 1 catch it (lines 100-101).

Overall, protobuf's limits keep a parser alive, not your service; set limits that fit your messages and validate what you parse.

### Section 4: Schema Rules

#### What You Will Learn

[`SchemaRulesTest`](src/test/java/com/javanibble/module_10/section_04/SchemaRulesTest.java) runs [`SchemaLinter`](src/main/java/com/javanibble/events/SchemaLinter.java) over the events schema and the legacy schema, using descriptors from Module 8.1. You'll learn:

* A linter in a unit test keeps schemas consistent. The events schema passes every rule (line 34).
* protoc accepts names in any style. The legacy schema compiles fine, but breaks five rules in seven places (lines 39-47).
* The package needs a version, so a `.v2` can sit beside `.v1` later (Module 6). The linter checks the package name against a pattern (`SchemaLinter` lines 50-51).
* Names are checked by pattern: PascalCase for messages and lower_snake_case for fields (`SchemaLinter` lines 59-64).
* Enum rules use the enum's own name. The zero value must be `<ENUM>_UNSPECIFIED`, and every value needs the `<ENUM>_` prefix (`SchemaLinter` lines 73-79). Protobuf scopes enum values like their enum, not inside it, so without a prefix two enums in a package could not both have an `ACTIVE`. One value can break both rules (lines 51-57).
* Nested types are checked too. The linter recurses into nested messages and enums (`SchemaLinter` lines 67-68), which is how it finds `Tier.GOLD` (line 62).
* A map field is compiled to a nested `HeadersEntry` message, so the linter sees and checks it like any other message (lines 69-70).

Overall, descriptors turn a team's schema rules into a plain unit test, which runs every time the schema changes.
