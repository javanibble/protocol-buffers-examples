# Module 3: Field Presence and Oneof

This module covers field presence: whether a field can tell "set to its default" from "not set". It compares plain proto3 scalars (implicit presence) with `optional` fields, oneofs and wrapper types (explicit presence), and shows how a `FieldMask` describes a partial update. It ends with tests that fail on purpose, one for each common presence bug.

## Table of Contents

- [Module 3: Field Presence and Oneof](#module-3-field-presence-and-oneof)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Customer Profiles](#the-domain-customer-profiles)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Implicit Presence](#section-1-implicit-presence)
    - [Section 2: Optional Fields](#section-2-optional-fields)
    - [Section 3: Oneof](#section-3-oneof)
    - [Section 4: Wrapper Types](#section-4-wrapper-types)
    - [Section 5: Field Masks](#section-5-field-masks)
    - [Section 6: Presence Failures](#section-6-presence-failures)

## The Domain: Customer Profiles

| Class | What it is | Rules |
| --- | --- | --- |
| [`profile.proto`](src/main/protobuf/customers/v1/profile.proto) | `CustomerProfile`, `PostalAddress`, `ProfileUpdate`, `UpdateProfileRequest`, `KycLevel` | Plain scalars, `optional` scalars, a `contact` oneof, wrapper types and a `FieldMask` |
| [`ProfileUpdates`](src/main/java/com/javanibble/customers/ProfileUpdates.java) | Two ways to apply a change | `mergeNaively` cannot reset to a default; `apply` applies every present field and rejects another customer's update or a negative limit |
| [`TransferLimits`](src/main/java/com/javanibble/customers/TransferLimits.java) | The daily transfer limit | Not set: the bank default of 10,000.00; 0: every transfer is blocked (`DailyLimitExceededException`) |
| [`ContactRouter`](src/main/java/com/javanibble/customers/ContactRouter.java) | Picks a notification channel from the oneof | No contact throws `NoContactException` |
| [`PartialUpdates`](src/main/java/com/javanibble/customers/PartialUpdates.java) | Applies an `UpdateProfileRequest` with `FieldMaskUtil` | Rejects an empty mask, unknown paths and the immutable `customer_id` |
| [`Profiles`](src/main/java/com/javanibble/customers/Profiles.java) | Reads presence-aware fields as `Optional` | |

## Test Helpers

[`TestProfiles`](src/test/java/com/javanibble/module_03/support/TestProfiles.java) gives `anna()`: email contact, opted in to marketing, 3 failed logins, and no limit, nickname, credit score or middle name.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-03` | 31 tests pass |
| Run the deliberately failing tests | `mvn test -pl module-03 -Dtest=PresenceFailuresDemoTest -DexcludedGroups=none` | 4 tests fail on purpose (3 failures, 1 error), and Maven reports `BUILD FAILURE` |

## Sections

### Section 1: Implicit Presence

#### What You Will Learn

[`ImplicitPresenceTest`](src/test/java/com/javanibble/module_03/section_01/ImplicitPresenceTest.java) shows what plain proto3 scalars cannot do. It builds on default values from Module 1.4. You'll learn:

* A plain scalar has no `hasX()` method, and its descriptor says `hasPresence()` is false (lines 28-29).
* Zero and "never set" are the same message. Neither is written, so the sizes, the messages and the parsed result are all equal (lines 37-39).
* `false` disappears too. Opting Anna out removes `marketing_opt_in` from the message entirely (line 46).
* `mergeFrom` cannot reset a field to its default. A patch that means "opt out and reset the counter" leaves Anna opted in with 3 failed logins, because `false` and `0` were never there to merge (lines 51-60). [`ProfileUpdates.mergeNaively`](src/main/java/com/javanibble/customers/ProfileUpdates.java) is exactly `toBuilder().mergeFrom(patch)` (line 23 there).
* Non-default values do merge, and the patch's empty `customer_id` leaves the current one alone (lines 69-70).

Overall, implicit presence saves bytes by treating the default as "nothing", which is a bug wherever the default is a real answer.

### Section 2: Optional Fields

#### What You Will Learn

[`OptionalFieldsTest`](src/test/java/com/javanibble/module_03/section_02/OptionalFieldsTest.java) uses `optional int64 daily_limit_cents` and the `optional` fields of `ProfileUpdate`. You'll learn:

* `optional` adds `hasX()`. An unset limit and a limit of 0 both return 0 from the getter, but only one of them `has` it (lines 40-43).
* A present default is written. A limit of 0 costs 2 bytes and is still present after parsing (lines 50-51).
* `clearX()` makes the field unset again, and [`Profiles.nickname`](src/main/java/com/javanibble/customers/Profiles.java) turns the presence check into an `Optional` (lines 61-62).
* Three states need presence. [`TransferLimits`](src/main/java/com/javanibble/customers/TransferLimits.java) uses the bank default when no limit is set, blocks everything at 0, and otherwise uses the customer's own limit (lines 71-73). A transfer of 1 cent against a 0 limit throws `DailyLimitExceededException` with the limit and customer id (lines 80-83).
* A sparse update message should use `optional` everywhere. [`ProfileUpdates.apply`](src/main/java/com/javanibble/customers/ProfileUpdates.java) checks `hasX()` for each field (lines 38-46 there), so it can opt Anna out and set a 0 limit, while leaving her name alone (lines 96-98). Compare that with Section 1.
* A rejected update changes nothing. The negative limit is checked before any field is copied, so the new name is not applied either (lines 110-113).
* `optional` is built on oneof. The field sits in a synthetic oneof called `_daily_limit_cents`, which `getRealContainingOneof()` ignores (lines 120-123).

Overall, `optional` gives a scalar explicit presence, so "0" and "not set" can mean different things.

### Section 3: Oneof

#### What You Will Learn

[`OneofTest`](src/test/java/com/javanibble/module_03/section_03/OneofTest.java) works with the `contact` oneof (email, phone or postal address). You'll learn:

* At most one member is set. Setting the phone after the email clears the email: `getContactCase()` is `PHONE`, `hasEmail()` is false and `getEmail()` is `""` (lines 37-39).
* The case enum is made for `switch`. [`ContactRouter`](src/main/java/com/javanibble/customers/ContactRouter.java) has one branch per member (lines 19-22 there) and routes Anna by email, SMS or post (lines 50-52).
* `CONTACT_NOT_SET` is a case too. After `clearContact()`, the router throws `NoContactException` with the customer id (lines 59-62).
* Oneof members have presence, even strings. An empty email is still "set" (lines 69-70).
* On the wire the last member wins. Concatenating a message with an email and one with a phone parses as phone (lines 79-83). Module 5.6 covers merging bytes.
* The descriptor lists one real oneof with three fields, next to the two synthetic oneofs of the `optional` fields from Section 2 (lines 91-94).

Overall, a oneof models "exactly one of these", keeps the members exclusive for you, and tells you which one is set.

### Section 4: Wrapper Types

#### What You Will Learn

[`WrapperTypesTest`](src/test/java/com/javanibble/module_03/section_04/WrapperTypesTest.java) uses `google.protobuf.Int32Value credit_score` and `StringValue middle_name`. You'll learn:

* A wrapper is a message with one `value` field, so the field holding it has presence like any message field: unset reads as absent (lines 34-35), and a wrapped 0 is present (lines 42-43).
* You read through `getValue()`, because the getter returns the wrapper (lines 52-53).
* An unset wrapper field returns the default wrapper, whose `getValue()` is `""` or 0, which looks like a real value. Check `hasX()` first (lines 60-61).
* Wrappers cost two extra bytes, the tag and length of the nested message: 5 bytes against 3 for an `optional` field with the same value (lines 69-70).

Overall, wrappers give presence to scalars by boxing them in a message; they still appear in many APIs, but `optional` does the same job more cheaply.

### Section 5: Field Masks

#### What You Will Learn

[`FieldMaskTest`](src/test/java/com/javanibble/module_03/section_05/FieldMaskTest.java) applies partial updates with [`PartialUpdates`](src/main/java/com/javanibble/customers/PartialUpdates.java). You'll learn:

* A mask lists the fields to change. A failed login count of 99 outside the mask is ignored, while `display_name` inside it is applied (lines 43-49).
* A masked field that is empty in the request is cleared, so Anna can opt out (lines 54-58). That comes from `setReplacePrimitiveFields(true)` in the merge options (`PartialUpdates` line 25); without it, the merge would ignore defaults just like Section 1.
* Paths reach into nested messages. `postal.city` changes the city and keeps the street (lines 72-73).
* Paths use the schema's `snake_case` names, and `FieldMaskUtil.isValid` checks them against the message type (lines 78-79).
* Bad masks are rejected before anything changes. An unknown path fails with the list of paths (lines 86-90), and the immutable `customer_id` is refused (lines 95-98); see the checks in `PartialUpdates` lines 37-44.
* A mask has a string form, and in JSON the paths become `lowerCamelCase` (lines 105-106). Module 7.4 shows that in a full JSON document.

Overall, a field mask separates "what to change" from "the new values", which makes clearing fields possible and protects the fields a caller didn't mention.

### Section 6: Presence Failures

#### What You Will Learn

[`PresenceFailuresDemoTest`](src/test/java/com/javanibble/module_03/section_06/PresenceFailuresDemoTest.java) fails on purpose. Run it with the command in [Running the Module](#running-the-module) and read each report. You'll learn:

* Expecting `mergeFrom` to opt out fails with `expected: <false> but was: <true>`, because `false` was never sent (line 34; Section 1).
* Expecting two oneof members fails with `expected: <anna@example.com> but was: <>`, because the phone replaced the email (line 42; Section 3).
* Reading an unset `optional` as a value returns 0, not the bank default (line 50). Only `hasX()` or [`TransferLimits`](src/main/java/com/javanibble/customers/TransferLimits.java) knows better (Section 2).
* A mask path in JSON case, `displayName`, is an error, not a failure: `PartialUpdates` throws `IllegalArgumentException` before the assertion is reached (lines 57-62; Section 5).

Overall, presence bugs don't throw; they return a plausible default, so tests must check the value you meant, not just that something came back.
