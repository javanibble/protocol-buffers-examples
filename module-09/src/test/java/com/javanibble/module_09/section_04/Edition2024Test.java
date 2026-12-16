package com.javanibble.module_09.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.DescriptorProtos.DescriptorProto;
import com.google.protobuf.DescriptorProtos.Edition;
import com.google.protobuf.DescriptorProtos.FileDescriptorProto;
import com.google.protobuf.DescriptorProtos.SymbolVisibility;

import com.javanibble.ledger.editions.Journal;
import com.javanibble.ledger.editions.JournalCheckpoint;
import com.javanibble.ledger.editions.JournalProto;

/**
 * Module 9.4 lab – Edition 2024: new defaults for Java, symbol visibility and option imports.
 * <ul>
 *   <li>Every top-level message gets its own Java file; {@code java_multiple_files} is no longer allowed.</li>
 *   <li>{@code features.(pb.java).nest_in_file_class = YES} puts one message back inside the outer class.</li>
 *   <li>{@code import option} loads a file for its options only; it is not a dependency of the code.</li>
 *   <li>{@code export} and {@code local} decide which messages other {@code .proto} files may use.</li>
 * </ul>
 * Visibility is checked by protoc when another {@code .proto} file imports this one; it does not change Java access.
 */
class Edition2024Test {

    private static final FileDescriptorProto FILE = JournalProto.getDescriptor().toProto();

    @Test
    void oneClassPerMessageByDefault() {
        assertNull(Journal.class.getEnclosingClass());                              // a top-level class
        assertEquals("com.javanibble.ledger.editions", Journal.class.getPackageName());
    }

    @Test
    void nestInFileClassOptsBackIn() {
        assertSame(JournalProto.class, JournalProto.JournalSnapshot.class.getEnclosingClass());
    }

    @Test
    void nestedMessagesStayNestedClasses() {
        assertSame(Journal.class, Journal.Posting.class.getEnclosingClass());
    }

    @Test
    void importOptionIsNotADependency() {
        assertEquals(List.of(), FILE.getDependencyList());
        assertEquals(List.of("google/protobuf/java_features.proto"), FILE.getOptionDependencyList());
        assertTrue(JournalProto.getDescriptor().getDependencies().isEmpty());         // nothing loaded at runtime
    }

    @Test
    void visibilityIsRecordedInTheDescriptor() {
        DescriptorProto journal = FILE.getMessageType(0);

        assertEquals(SymbolVisibility.VISIBILITY_UNSET, journal.getVisibility());            // top level: exported
        assertEquals(SymbolVisibility.VISIBILITY_EXPORT, journal.getNestedType(0).getVisibility());   // Posting
        assertEquals(SymbolVisibility.VISIBILITY_UNSET, journal.getNestedType(1).getVisibility());     // Cursor: local
        assertEquals(SymbolVisibility.VISIBILITY_LOCAL, FILE.getMessageType(1).getVisibility());     // JournalCheckpoint
    }

    @Test
    void localMessagesAreStillPublicJavaClasses() {
        JournalCheckpoint checkpoint = JournalCheckpoint.newBuilder().setJournalId("J-1").setOffset(5).build();

        assertEquals(5, checkpoint.getOffset());
    }

    @Test
    void theFileRecordsItsEdition() {
        assertEquals(Edition.EDITION_2024, FILE.getEdition());
    }

    @Test
    void messagesWorkAsBefore() throws Exception {
        Journal journal = Journal.newBuilder()
                .setId("J-1")
                .addPostings(Journal.Posting.newBuilder().setAccountIban("NL91ABNA0417164300").setAmountCents(-500))
                .addPostings(Journal.Posting.newBuilder().setAccountIban("DE89370400440532013000").setAmountCents(500))
                .build();

        Journal copy = Journal.parseFrom(journal.toByteArray());

        assertEquals(journal, copy);
        assertEquals(0, copy.getPostingsList().stream().mapToLong(Journal.Posting::getAmountCents).sum());
    }
}
