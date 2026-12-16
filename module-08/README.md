# Module 8: Reflection and Dynamic Messages

This module looks at protobuf from the schema side. Every generated class carries descriptors that describe its file, messages, fields, enums and services. The reflection API reads and writes any message through those descriptors. Custom options attach your own metadata to a schema. `DynamicMessage` works with types that have no generated class, and descriptor sets let you ship a compiled schema and load it at runtime.

## Table of Contents

- [Module 8: Reflection and Dynamic Messages](#module-8-reflection-and-dynamic-messages)
  - [Table of Contents](#table-of-contents)
  - [The Domain: OAuth Tokens](#the-domain-oauth-tokens)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Descriptors](#section-1-descriptors)
    - [Section 2: The Reflection API](#section-2-the-reflection-api)
    - [Section 3: Custom Options](#section-3-custom-options)
    - [Section 4: Dynamic Messages](#section-4-dynamic-messages)
    - [Section 5: Descriptor Sets](#section-5-descriptor-sets)

## The Domain: OAuth Tokens

| Class | What it is | Rules |
| --- | --- | --- |
| [`options.proto`](src/main/protobuf/oauth/v1/options.proto) | Custom options: `sensitive` (50001) and `mask_with` (50002) on fields, `audit_name` (50003) on messages | Extensions of `google.protobuf.FieldOptions` and `MessageOptions` |
| [`token.proto`](src/main/protobuf/oauth/v1/token.proto) | `ClientCredentials`, `TokenRequest`, `TokenResponse`, `RevokeRequest`, `GrantType` and the `TokenService` service | Secrets are marked `[(sensitive) = true]`; `code` also has `mask_with = "<code>"` |
| [`SensitiveFieldMasker`](src/main/java/com/javanibble/oauth/SensitiveFieldMasker.java) | Masks every sensitive field of any message, at any depth, before it is logged | Strings get their `mask_with` or `****`, bytes are cleared, other types are refused |
| [`MessageFlattener`](src/main/java/com/javanibble/oauth/MessageFlattener.java) | Turns any message into a map of dotted paths, such as `client.client_id` | Only set fields; enums become their names |
| [`DescriptorCatalog`](src/main/java/com/javanibble/oauth/DescriptorCatalog.java) | Loads a `FileDescriptorSet` and parses bytes by type name | Files are built dependencies first; an unknown type throws `IllegalArgumentException` |

The module's [`pom.xml`](pom.xml) asks the protobuf plugin to write `descriptors/oauth.desc`, with imports included, into the build output.

## Test Helpers

[`SampleTokens`](src/test/java/com/javanibble/module_08/support/SampleTokens.java) gives `codeRequest()` (an authorization-code `TokenRequest` for the "fintech-app" client) and `bearer()` (a `TokenResponse` with an access and a refresh token), plus the secrets they hold as constants.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-08` | 34 tests pass |
| Run one section | `mvn test -pl module-08 -Dtest='com/javanibble/module_08/section_03/*'` | 7 tests pass |

## Sections

### Section 1: Descriptors

#### What You Will Learn

[`DescriptorsTest`](src/test/java/com/javanibble/module_08/section_01/DescriptorsTest.java) walks the descriptors of `token.proto`. You'll learn:

* A `FileDescriptor` describes the whole `.proto` file. It knows the file's name, package, imports and message types (lines 38-45), and the generated `TokenProto` class hands it out.
* A `FieldDescriptor` holds everything about one field: number, type, whether it repeats and its full name (lines 52-55). Looking a field up by name or by number gives the same object (line 56).
* Message fields point to their own descriptor. `getMessageType()` on the `client` field leads to `ClientCredentials` (lines 63-64).
* Enums have descriptors too. You can find a value by number (line 72), and the field's enum type is the same object as the enum's own descriptor (line 73).
* Services are described even though Java generates no service code here. A `ServiceDescriptor` lists methods with their input and output types (lines 83-86), which is what gRPC builds on.
* A descriptor is itself a protobuf message. `toProto()` turns it into a `DescriptorProto` (lines 91-95), which Section 5 ships as bytes.

Overall, the schema is not lost after code generation: every message can tell you exactly what it is.

### Section 2: The Reflection API

#### What You Will Learn

[`ReflectionTest`](src/test/java/com/javanibble/module_08/section_02/ReflectionTest.java) reads and writes messages through descriptors only, and uses [`MessageFlattener`](src/main/java/com/javanibble/oauth/MessageFlattener.java) as one generic method for every type. You'll learn:

* `Message` has generic getters. `getField` and `hasField` take a `FieldDescriptor` instead of a typed method (lines 39-43).
* `getAllFields()` returns only the fields that are set, in field-number order (lines 49-53). That is the loop both production classes are built on (`MessageFlattener` line 33, `SensitiveFieldMasker` line 33).
* Builders write the same way. `setField` and `addRepeatedField` fill a builder without its typed setters (lines 59-64).
* Types are checked at runtime, not by the compiler. Setting the `int32` field `expires_in` to a `String` throws `IllegalArgumentException` (line 73).
* Enums come back as `EnumValueDescriptor`, not as the generated Java enum (lines 79-82), so `MessageFlattener` turns them into names (line 48).
* `clearField` resets one field generically (lines 88-91).
* Nested messages are just more fields. `MessageFlattener` recurses into them and builds dotted paths such as `client.client_secret` (lines 96-104; `MessageFlattener` lines 37-43).

Overall, reflection trades the compiler's type checks for code that works on any message, which is how libraries such as `JsonFormat` and `TextFormat` work.

### Section 3: Custom Options

#### What You Will Learn

[`CustomOptionsTest`](src/test/java/com/javanibble/module_08/section_03/CustomOptionsTest.java) reads the options from `options.proto` and uses them in [`SensitiveFieldMasker`](src/main/java/com/javanibble/oauth/SensitiveFieldMasker.java). You'll learn:

* A custom option is an extension of an options message. You read it with `getOptions().getExtension(...)` on the descriptor (lines 36-37), and an unset option returns its default, `false` (line 38).
* Message options work the same way. `audit_name` is `"token.request"` on `TokenRequest` and empty on `RevokeRequest` (lines 43-44).
* Options can drive code. Filtering fields with `isSensitive` finds `code` and `refresh_token`; `client_secret` lives one level down in `ClientCredentials` (lines 49-54).
* The masker hides secrets at any depth. It recurses into message fields (`SensitiveFieldMasker` lines 37-46) and uses `mask_with` where it is set (lines 61-62; `SensitiveFieldMasker` lines 62-64), while ordinary fields are kept (line 63).
* Masking returns a copy. The original message still holds its secret (line 72), and unset secrets stay unset (line 79).
* One masker serves every message type and keeps the type. `toLogLine` prints one safe line (lines 86-88), and `mask` returns a `TokenResponse` for a `TokenResponse` (line 89).

Overall, custom options put rules such as "this field is secret" into the schema itself, where every generic tool can find them.

### Section 4: Dynamic Messages

#### What You Will Learn

[`DynamicMessageTest`](src/test/java/com/javanibble/module_08/section_04/DynamicMessageTest.java) builds and reads `TokenResponse` as a `DynamicMessage`, with no generated class involved. You'll learn:

* A `DynamicMessage` needs only a descriptor. Its bytes are the same as the generated class's, so `TokenResponse.parseFrom` reads them back (lines 33-41).
* It also reads bytes written by generated code, and prints the same text format (lines 46-49).
* A dynamic message equals the generated message with the same content (line 56). Equality compares the descriptor and the field values, not the Java class (line 57).
* A typo in a field name is not an error. `findFieldByName` returns `null` (line 62), so check before you use the result.
* A field from another message type is rejected with `IllegalArgumentException` (lines 70-71).
* `TextFormat.merge` fills a dynamic builder too (lines 76-81). Generic tools work the same on both kinds of message.

Overall, `DynamicMessage` is the generated class without the code generation: you can handle types that only arrive at runtime.

### Section 5: Descriptor Sets

#### What You Will Learn

[`DescriptorSetTest`](src/test/java/com/javanibble/module_08/section_05/DescriptorSetTest.java) loads the descriptor set that protoc wrote during the build, using [`DescriptorCatalog`](src/main/java/com/javanibble/oauth/DescriptorCatalog.java), and builds on Section 4. You'll learn:

* With imports included, the set is self-contained. It holds `empty.proto` and `descriptor.proto` before the module's own files (lines 43-44), and `DescriptorCatalog` builds each file after its dependencies (`DescriptorCatalog` lines 108-113).
* A loaded catalog parses bytes by type name into a `DynamicMessage` (lines 57-63; `DescriptorCatalog` line 96).
* A loaded descriptor is a different object with the same fields (lines 70-72). protoc also fills in each field's `json_name`, such as `redirectUri` (line 73).
* Custom options are lost without an `ExtensionRegistry`. Parsed without one, `isSensitive` is `false` and the option sits in the unknown fields as field 50001 (lines 84-85). This is the trap behind any tool that reads schemas from a file.
* With `OptionsProto.registerAllExtensions` in a registry, the same set gives the masker what it needs (lines 90-96; `DescriptorCatalog` line 60).
* An unknown type name throws `IllegalArgumentException` with the name in the message (lines 101-103).
* You can build a set from generated code too, by collecting each file's `toProto()` (lines 108-117).

Overall, a descriptor set is a schema you can ship as bytes, and it is how schema registries and gRPC server reflection pass types around.
