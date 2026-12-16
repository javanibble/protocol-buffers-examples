# Protocol Buffers Examples

[![Java 26](https://img.shields.io/badge/Java-26-blue)](https://openjdk.org/projects/jdk/26/)
[![Protocol Buffers 4.37.0](https://img.shields.io/badge/Protocol%20Buffers-4.37.0-4285F4)](https://protobuf.dev/)
[![JUnit 6.1.3](https://img.shields.io/badge/JUnit-6.1.3-25A162)](https://docs.junit.org/6.1.3/)
[![Maven 3.9](https://img.shields.io/badge/Maven-3.9-C71A36)](https://maven.apache.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

Protocol Buffers Examples is a hands-on repository that teaches Google's Protocol Buffers in Java through runnable tests. Each concept is a JUnit test that writes a `.proto` schema into practice: building messages, turning them into bytes, reading them back, and checking exactly what happened on the way. The schemas are compiled by Maven during the build, so you only need a JDK and Maven to run everything.

The course starts with your first message and moves through scalar types, field presence, the well-known types and the binary wire format, then on to schema evolution, the JSON mapping, reflection, proto2 and Editions, and the patterns for running protobuf in production. Every module has its own small banking, payments or identity domain, from IBAN-validated accounts to OAuth tokens and ledger entries, and some classes fail on purpose so you can learn to read protobuf's error messages.

## Table of Contents
- [Protocol Buffers Examples](#protocol-buffers-examples)
  - [Table of Contents](#table-of-contents)
  - [Getting Started](#getting-started)
    - [Prerequisites](#prerequisites)
    - [Build and Test](#build-and-test)
  - [Course Modules](#course-modules)
  - [Running Tests](#running-tests)
  - [Deliberately Failing Tests](#deliberately-failing-tests)
  - [Technology Stack](#technology-stack)
  - [Resources](#resources)
  - [License](#license)

## Getting Started

### Prerequisites

- **JDK 26 or later.** The build compiles with `--release 26`, so an older JDK fails, even though protobuf-java itself runs on Java 8.
- **Maven 3.9 or later.** The project has no Maven Wrapper, so Maven must be installed. It was tested with Maven 3.9.16.
- **No `protoc` install.** The protobuf Maven plugin downloads `protoc` 4.37.0 for your platform on the first build, so that build needs internet access.

### Build and Test

```bash
git clone https://github.com/javanibble/protocol-buffers-examples.git
cd protocol-buffers-examples
mvn test
```

The build should end with `BUILD SUCCESS`. Each module compiles the `.proto` files in its `src/main/protobuf` folder to Java under `target/generated-sources/protobuf` before its tests run. Open that folder to read the generated code.

## Course Modules

| Module | Level | Topics | Domain under test |
| --- | --- | --- | --- |
| [1. Foundations](module-01/) | Beginner | Your first `.proto` file and message, builders and immutability, the generated code, default values, equality and text format, reading failures | Bank accounts with IBAN validation |
| [2. Scalar Types and Collections](module-02/) | Beginner | Numeric types, exact money, strings and bytes, enums, repeated fields, maps, nested messages | Payments and payment batches |
| [3. Field Presence and Oneof](module-03/) | Intermediate | Implicit presence, `optional` fields, oneof, wrapper types, field masks, presence bugs | Customer profiles and transfer limits |
| [4. Well-Known Types](module-04/) | Intermediate | `Timestamp`, `Duration`, `Any`, `Empty`, `Struct` and `Value` | An audit log |
| [5. The Binary Wire Format](module-05/) | Intermediate | Tags and wire types, varints and ZigZag, length-delimited fields and packed lists, coded streams, delimited streams, merging, corrupt data | Transfers and a transfer journal |
| [6. Schema Evolution](module-06/) | Intermediate to Advanced | Adding fields, unknown fields, reserved fields, compatible type changes, evolving enums, breaking changes | Two versions of a customer schema |
| [7. JSON Mapping](module-07/) | Intermediate | Printing JSON, printer options, parsing JSON, well-known types in JSON, `json_name` and oneofs, JSON failures | Open banking consents |
| [8. Reflection and Dynamic Messages](module-08/) | Advanced | Descriptors, the reflection API, custom options, `DynamicMessage`, descriptor sets | OAuth token requests and responses |
| [9. Proto2 and Editions](module-09/) | Advanced | proto2 syntax, extensions, Edition 2023 features, Edition 2024, migrating to Editions | A bank ledger |
| [10. Production Patterns](module-10/) | Advanced | Domain mapping and validation, event envelopes, parser limits, schema rules | Payment events |

## Running Tests

Run these commands from the repository root.

| Goal | Command |
| --- | --- |
| Run everything | `mvn test` |
| Run one module | `mvn test -pl module-05` |
| Run one section | `mvn test -pl module-05 -Dtest='com/javanibble/module_05/section_02/*'` |
| Run one class | `mvn test -pl module-03 -Dtest=OneofTest` |
| Run one test method | `mvn test -pl module-01 -Dtest=DefaultValuesTest#gettersNeverReturnNull` |

Every module builds on its own and shares no code with the others, so `-pl module-NN` is all you need.

## Deliberately Failing Tests

Some classes fail on purpose so you can read protobuf's failure messages. They carry the `expected-failure-tests` tag, which the parent POM excludes by default. To run one, clear the filter and name the class:

```bash
mvn test -pl module-01 -Dtest=DeliberatelyFailingTest -DexcludedGroups=none
```

Maven reports `BUILD FAILURE` for these runs. That is the expected result. Each test method has a comment with the gist of the message it produces. Other modules show failures inside passing tests with `assertThrows`.

| Module | Class | Result |
| --- | --- | --- |
| 1 | `DeliberatelyFailingTest` | 5 tests fail (3 failures, 2 errors) |
| 3 | `PresenceFailuresDemoTest` | 4 tests fail (3 failures, 1 error) |
| 5 | `WireFormatFailuresDemoTest` | 4 tests fail (3 failures, 1 error) |
| 7 | `JsonFailuresDemoTest` | 5 tests fail (3 failures, 2 errors) |

## Technology Stack

| Tool | Version | Used for | Scope |
| --- | --- | --- | --- |
| [protobuf-java](https://protobuf.dev/reference/java/) | 4.37.0, through `protobuf-bom` | The runtime for generated messages, descriptors and the wire format | All modules |
| [protobuf-java-util](https://protobuf.dev/reference/java/api-docs/com/google/protobuf/util/package-summary.html) | 4.37.0, through `protobuf-bom` | `JsonFormat`, `Timestamps`, `Durations`, `Structs` and `FieldMaskUtil` | Modules 3, 4, 7, 10 |
| [protoc](https://github.com/protocolbuffers/protobuf/releases/tag/v37.0) | 4.37.0 (protobuf v37.0) | Compiles `.proto` files to Java, and writes a descriptor set in Module 8 | All modules |
| [protobuf-maven-plugin](https://ascopes.github.io/protobuf-maven-plugin/) | 5.1.13 | Downloads `protoc` and runs it during the build | All modules |
| [JUnit Jupiter](https://junit.org/) | 6.1.3, through `junit-bom` | Test framework | All modules |
| [Maven Compiler Plugin](https://maven.apache.org/plugins/maven-compiler-plugin/) | 3.16.0 | Compiles with `-parameters` for readable parameterized test names | All modules |
| [Maven Surefire Plugin](https://maven.apache.org/surefire/maven-surefire-plugin/) | 3.7.0 | Runs the tests and excludes the `expected-failure-tests` tag | All modules |

## Resources

- [Protocol Buffers Documentation](https://protobuf.dev/)
- [Language Guide (proto3)](https://protobuf.dev/programming-guides/proto3/)
- [Language Guide (proto2)](https://protobuf.dev/programming-guides/proto2/)
- [Language Guide (editions)](https://protobuf.dev/programming-guides/editions/)
- [Feature Settings for Editions](https://protobuf.dev/editions/features/)
- [Field Presence](https://protobuf.dev/programming-guides/field_presence/)
- [Encoding](https://protobuf.dev/programming-guides/encoding/)
- [ProtoJSON Format](https://protobuf.dev/programming-guides/json/)
- [Java Generated Code Guide](https://protobuf.dev/reference/java/java-generated/)
- [Java API Reference](https://protobuf.dev/reference/java/api-docs/overview-summary.html)
- [Well-Known Types Reference](https://protobuf.dev/reference/protobuf/google.protobuf/)
- [Proto Best Practices](https://protobuf.dev/best-practices/dos-donts/)
- [JUnit 6.1.3 User Guide](https://docs.junit.org/6.1.3/)

## License

Released under the [MIT License](LICENSE).
