package com.javanibble.transfers;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.google.protobuf.InvalidProtocolBufferException;

import com.javanibble.transfers.v1.Transfer;

/**
 * An append-only file of transfers, one length-prefixed message after another.
 * <p>
 * Protobuf messages do not mark where they end, so two messages written back to back parse as one merged message.
 * The journal uses {@code writeDelimitedTo}, which writes the size as a varint before each message, and
 * {@code parseDelimitedFrom}, which reads one message and returns {@code null} at the end of the file (Module 5.5).
 * A damaged entry stops the read with a {@link CorruptJournalException} that says how many entries were good.
 */
public final class TransferJournal {

    private final Path file;

    public TransferJournal(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    public void append(Transfer transfer) {
        Objects.requireNonNull(transfer, "transfer");
        try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            transfer.writeDelimitedTo(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<Transfer> readAll() {
        if (!Files.exists(file)) {
            return List.of();
        }
        List<Transfer> transfers = new ArrayList<>();
        try (InputStream in = Files.newInputStream(file)) {
            Transfer next;
            while ((next = Transfer.parseDelimitedFrom(in)) != null) {
                transfers.add(next);
            }
        } catch (InvalidProtocolBufferException e) {
            throw new CorruptJournalException(transfers.size(), e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return List.copyOf(transfers);
    }
}
