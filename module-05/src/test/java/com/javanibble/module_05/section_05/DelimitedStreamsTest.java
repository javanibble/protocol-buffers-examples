package com.javanibble.module_05.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.javanibble.module_05.support.SampleTransfers;
import com.javanibble.transfers.CorruptJournalException;
import com.javanibble.transfers.TransferJournal;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.5 lab – several messages in one stream.
 * <ul>
 *   <li>A message has no end marker: two messages back to back parse as <em>one</em> merged message.</li>
 *   <li>{@code writeDelimitedTo} writes the size as a varint first; {@code parseDelimitedFrom} reads one message.</li>
 *   <li>{@code parseDelimitedFrom} returns {@code null} at a clean end of the stream.</li>
 * </ul>
 * Whenever messages share a file, socket or Kafka-style log, frame them: length-prefixed, or one per record.
 */
class DelimitedStreamsTest {

    @Test
    void backToBackMessagesMergeIntoOne() throws Exception {
        var out = new ByteArrayOutputStream();
        SampleTransfers.transfer(1).writeTo(out);
        SampleTransfers.transfer(2).writeTo(out);

        Transfer parsed = Transfer.parseFrom(out.toByteArray());

        assertEquals(2, parsed.getId());                          // the second id won ...
        assertEquals(4, parsed.getFeeCodesCount());               // ... and the fee codes of both were appended
    }

    @Test
    void delimitedWritesTheSizeFirst() throws Exception {
        Transfer transfer = SampleTransfers.transfer(1);
        var out = new ByteArrayOutputStream();

        transfer.writeDelimitedTo(out);

        byte[] bytes = out.toByteArray();
        assertEquals(transfer.getSerializedSize(), bytes[0]);     // under 128, so the size fits in one byte
        assertEquals(transfer.getSerializedSize() + 1, bytes.length);
    }

    @Test
    void readOneAtATimeUntilNull() throws Exception {
        var out = new ByteArrayOutputStream();
        SampleTransfers.transfer(1).writeDelimitedTo(out);
        SampleTransfers.transfer(2).writeDelimitedTo(out);
        var in = new ByteArrayInputStream(out.toByteArray());

        assertEquals(1, Transfer.parseDelimitedFrom(in).getId());
        assertEquals(2, Transfer.parseDelimitedFrom(in).getId());
        assertNull(Transfer.parseDelimitedFrom(in));              // end of stream
    }

    @Test
    void theJournalKeepsEntriesApartAndInOrder(@TempDir Path dir) {
        TransferJournal journal = new TransferJournal(dir.resolve("transfers.pb"));

        journal.append(SampleTransfers.transfer(1));
        journal.append(SampleTransfers.transfer(2));
        journal.append(SampleTransfers.transfer(3));

        assertEquals(List.of(1L, 2L, 3L), journal.readAll().stream().map(Transfer::getId).toList());
    }

    @Test
    void aMissingJournalIsEmpty(@TempDir Path dir) {
        assertEquals(List.of(), new TransferJournal(dir.resolve("none.pb")).readAll());
    }

    @Test
    void aTruncatedLastEntryIsReported(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("transfers.pb");
        TransferJournal journal = new TransferJournal(file);
        journal.append(SampleTransfers.transfer(1));
        journal.append(SampleTransfers.transfer(2));
        byte[] bytes = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(bytes, bytes.length - 3));           // a crash during the second write

        var e = assertThrows(CorruptJournalException.class, journal::readAll);

        assertEquals(1, e.validEntries());
    }
}
