# Module 5: The Binary Wire Format

This module opens up the bytes. It covers tags and wire types, varints and ZigZag, length-delimited values and packed lists, the coded streams that generated code is built on, framing several messages in one stream, why concatenating messages merges them, and what happens to damaged or mismatched bytes.

## Table of Contents

- [Module 5: The Binary Wire Format](#module-5-the-binary-wire-format)
  - [Table of Contents](#table-of-contents)
  - [The Domain: Transfers](#the-domain-transfers)
  - [Test Helpers](#test-helpers)
  - [Running the Module](#running-the-module)
  - [Sections](#sections)
    - [Section 1: Tags and Wire Types](#section-1-tags-and-wire-types)
    - [Section 2: Varints and ZigZag](#section-2-varints-and-zigzag)
    - [Section 3: Length-Delimited Fields and Packed Lists](#section-3-length-delimited-fields-and-packed-lists)
    - [Section 4: Coded Streams](#section-4-coded-streams)
    - [Section 5: Delimited Streams](#section-5-delimited-streams)
    - [Section 6: Merging](#section-6-merging)
    - [Section 7: Corrupt Data](#section-7-corrupt-data)

## The Domain: Transfers

| Class | What it is | Rules |
| --- | --- | --- |
| [`transfer.proto`](src/main/protobuf/transfers/v1/transfer.proto) | `Transfer` and `Reference` | Field types chosen to use every proto3 wire type: VARINT, I64, LEN and I32 |
| [`WireInspector`](src/main/java/com/javanibble/transfers/WireInspector.java) | Decodes bytes into (field number, wire type, value) records without a schema | Rejects the deprecated group wire types |
| [`ManualTransferCodec`](src/main/java/com/javanibble/transfers/ManualTransferCodec.java) | Writes and reads four `Transfer` fields by hand with `CodedOutputStream` and `CodedInputStream` | Skips defaults when writing and unknown fields when reading |
| [`TransferJournal`](src/main/java/com/javanibble/transfers/TransferJournal.java) | An append-only file of length-prefixed transfers | A damaged entry throws `CorruptJournalException` with the number of good entries before it |
| [`Hex`](src/main/java/com/javanibble/transfers/Hex.java) | Prints bytes as `"08 96 01"` and parses them back | |

## Test Helpers

[`SampleTransfers`](src/test/java/com/javanibble/module_05/support/SampleTransfers.java) builds `transfer(id)`: 25.00 from Anna to Jan, with a balance delta of -25.00, two fee codes and a reference.

## Running the Module

| Goal | Command | Result |
| --- | --- | --- |
| Run the module | `mvn test -pl module-05` | 51 tests pass |
| Run the deliberately failing tests | `mvn test -pl module-05 -Dtest=WireFormatFailuresDemoTest -DexcludedGroups=none` | 4 tests fail on purpose (3 failures, 1 error), and Maven reports `BUILD FAILURE` |

## Sections

### Section 1: Tags and Wire Types

#### What You Will Learn

[`TagsAndWireTypesTest`](src/test/java/com/javanibble/module_05/section_01/TagsAndWireTypesTest.java) reads the bytes of a transfer field by field. It builds on Module 1.1, where you first saw `toByteArray()`. You'll learn:

* An id of 150 is the three bytes `08 96 01`: one tag byte and a two-byte value (line 35). This is the first example of the official encoding guide.
* A tag is the field number shifted left by three bits, plus the wire type, so field 2 as LEN is `0x12` (lines 40-43). `WireFormat.getTagFieldNumber` and `getTagWireType` take a tag apart again (lines 46-47).
* Each field type maps to one of four wire types: `int64` to VARINT, `string` to LEN, `fixed64` to I64 and `fixed32` to I32. [`WireInspector`](src/main/java/com/javanibble/transfers/WireInspector.java) decodes them without the schema (lines 52-65), reading each tag and splitting it (`WireInspector` lines 71-73).
* Field names never travel. The bytes of a full transfer hold only field numbers (lines 72-74), which is why changing a number breaks compatibility and renaming a field doesn't (Module 6).
* Field numbers 1 to 15 have a one-byte tag, 16 and up need two, and the highest number, 2^29 - 1, needs five (lines 79-81).
* Fields can arrive in any order. Reversed bytes parse fine, and Java writes them back in field-number order (lines 86-92).

Overall, a message on the wire is just a sequence of numbered, typed values, and the schema is what gives them names.

### Section 2: Varints and ZigZag

#### What You Will Learn

[`VarintsAndZigZagTest`](src/test/java/com/javanibble/module_05/section_02/VarintsAndZigZagTest.java) measures and reads variable-length integers. You'll learn:

* A varint uses 7 bits per byte, so 0 to 127 take one byte, 128 takes two, and the largest `long` takes nine (lines 24-37).
* The bytes come low group first, with the top bit meaning "more follows": 300 is `ac 02` (lines 43-44).
* A negative `int64` is always ten bytes, because it is written as a huge unsigned number (line 51; the `-1` case on line 33).
* ZigZag maps signed numbers to unsigned ones by alternating: 0, -1, 1, -2, 2 become 0, 1, 2, 3, 4 (lines 54-64).
* So a negative `sint64` stays small: -1 is the single byte `01` (line 70), and the same refund of -25.00 takes 3 bytes as `sint64` against 11 as `int64` (lines 78-79).
* ZigZag has a small price: a positive `sint64` can take one byte more than the same `int64` (lines 85-86).

Overall, varints make small numbers cheap, and ZigZag extends that to small negative numbers, so pick the type that matches the values you expect.

### Section 3: Length-Delimited Fields and Packed Lists

#### What You Will Learn

[`LengthDelimitedTest`](src/test/java/com/javanibble/module_05/section_03/LengthDelimitedTest.java) looks at the LEN wire type. You'll learn:

* A string is a tag, a length and the UTF-8 bytes: `"NL91"` is `12 04 4e 4c 39 31` (lines 32-33).
* A nested message is a LEN field whose content is exactly that message's own bytes (lines 43-46).
* proto3 packs repeated scalars into one LEN block: `3a 03 01 02 03` (lines 53-54). With `[packed = false]` every element gets its own tag (lines 61-62).
* A parser accepts both forms for any repeated scalar, so the fee codes parse from unpacked bytes too (lines 67-71).
* An empty list writes nothing at all (line 76).
* LEN bytes don't say what they are. The same bytes read as a strange four-character `from_iban` string, or as a `Reference`, depending on the schema you apply (lines 81-87).

Overall, LEN is the wire type for anything with a length, and only the schema knows whether it holds text, bytes, a message or a list.

### Section 4: Coded Streams

#### What You Will Learn

[`CodedStreamsTest`](src/test/java/com/javanibble/module_05/section_04/CodedStreamsTest.java) compares generated code with [`ManualTransferCodec`](src/main/java/com/javanibble/transfers/ManualTransferCodec.java), which does the same work by hand. You'll learn:

* Writing by hand with `CodedOutputStream` gives exactly the bytes generated code produces (line 35). The codec skips defaults, as Module 1.4 showed generated code does.
* Sizes are computed before writing. The codec adds up `computeInt64Size` and friends, the same total as `getSerializedSize()` (lines 40-41), and `checkNoSpaceLeft()` confirms the array was filled exactly (`ManualTransferCodec` line 40).
* Reading is a loop over `readTag()` with a `switch` on the tag value (lines 70-78 there), and the result equals the original (line 46).
* Unknown tags are skipped with `skipField`, which is how an older reader copes with newer data: the full transfer decodes with its id but without `to_iban` or fee codes (lines 51-57; `ManualTransferCodec` line 80).
* `writeTo(OutputStream)` writes straight to a stream without building an array first (lines 64-67).

Overall, generated code is a tidy wrapper around tag-and-value writes and a tag-switch read loop, and you can write both by hand when you need to.

### Section 5: Delimited Streams

#### What You Will Learn

[`DelimitedStreamsTest`](src/test/java/com/javanibble/module_05/section_05/DelimitedStreamsTest.java) puts several transfers in one stream and in [`TransferJournal`](src/main/java/com/javanibble/transfers/TransferJournal.java). You'll learn:

* Messages have no end marker. Two transfers written back to back parse as one: the second id wins and both lists of fee codes are appended (lines 41-42).
* `writeDelimitedTo` writes the size as a varint first, here a single byte (lines 53-54).
* `parseDelimitedFrom` reads one message at a time and returns `null` at the end of the stream (lines 64-66).
* The journal frames every entry this way (`TransferJournal` lines 37 and 50), so three appended transfers come back as three, in order (line 77). A journal file that doesn't exist yet is simply empty (line 82).
* A damaged last entry, such as one cut short by a crash, throws `CorruptJournalException` saying one entry was valid (lines 92-96).

Overall, whenever messages share a stream you have to frame them, and a varint length prefix is the standard protobuf way to do it.

### Section 6: Merging

#### What You Will Learn

[`MergingTest`](src/test/java/com/javanibble/module_05/section_06/MergingTest.java) shows what happens when the same field appears more than once on the wire. You'll learn:

* Concatenation is merging. For a scalar the last value wins, and repeated values are appended (lines 39-45).
* Nested messages merge field by field: the end-to-end id from the first part stays, and the remittance from the second replaces the first (lines 59-60).
* `builder.mergeFrom(bytes)` follows the same rules (lines 69-70), as `mergeFrom(message)` did in Module 1.2.
* Serialization is not canonical. Two equal messages whose map entries were added in a different order give different bytes (lines 78-79).
* Deterministic serialization sorts map keys, so those two messages give the same bytes (line 87), once `useDeterministicSerialization()` is turned on for the stream (line 93).

Overall, the wire format is designed to be merged, so equal messages can have different bytes, and you should compare messages rather than their serialized form.

### Section 7: Corrupt Data

#### What You Will Learn

[`CorruptDataTest`](src/test/java/com/javanibble/module_05/section_07/CorruptDataTest.java) feeds damaged and mismatched bytes to the parser. You'll learn:

* Broken framing throws `InvalidProtocolBufferException`: a negative length (lines 29-34), a varint that never ends (lines 39-43) and an invalid wire type (lines 48-52) each have their own message.
* Bytes of another message type parse silently. A transfer read as a `Reference` fills `remittance` with the IBAN, because field 2 is a string in both, and keeps everything else as unknown fields (lines 59-62).
* A known field number with the wrong wire type is not an error either; it is kept as an unknown field (lines 67-72).

[`WireFormatFailuresDemoTest`](src/test/java/com/javanibble/module_05/section_07/WireFormatFailuresDemoTest.java) fails on purpose. Run it with the command in [Running the Module](#running-the-module). You'll learn:

* `assertEquals` on concatenated bytes shows the merged message, with id 2 and four fee codes, against the expected transfer 1 (line 34; Section 5).
* `assertThrows` reports "nothing was thrown" when a transfer is parsed as a `Reference` (line 42).
* A negative length makes the test an error, not a failure (line 49).
* `assertArrayEquals` on two equal messages with maps points to the first byte that differs (line 58; Section 6).

Overall, protobuf checks that bytes are well-formed, not that they mean what you think, so type and integrity checks are up to you.
