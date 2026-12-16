package com.javanibble.module_07.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.v1.Consent;
import com.javanibble.module_07.support.SampleConsents;

/**
 * Module 7.2 lab – the options of {@code JsonFormat.printer()}.
 * <ul>
 *   <li>Each option returns a new, immutable printer; build it once and reuse it.</li>
 *   <li>{@code alwaysPrintFieldsWithNoPresence()} writes defaults for fields without presence.</li>
 *   <li>{@code preservingProtoFieldNames()} keeps {@code snake_case}; {@code printingEnumsAsInts()} writes numbers.</li>
 *   <li>{@code omittingInsignificantWhitespace()} gives one line; {@code sortingMapKeys()} gives stable map order.</li>
 * </ul>
 * Every option changes the JSON other systems receive, so pick them once, per API, and keep them.
 */
class PrinterOptionsTest {

    @Test
    void printDefaultsToo() throws Exception {
        String json = JsonFormat.printer()
                .alwaysPrintFieldsWithNoPresence()
                .omittingInsignificantWhitespace()
                .print(SampleConsents.minimal());

        assertTrue(json.contains("\"clientId\":\"\""));
        assertTrue(json.contains("\"maxAmountCents\":\"0\""));
        assertTrue(json.contains("\"metadata\":{}"));
        assertFalse(json.contains("createdAt"));           // message fields have presence: still left out
        assertFalse(json.contains("redirectUri"));         // so does an optional field
    }

    @Test
    void protoNamesAndEnumNumbers() throws Exception {
        String json = JsonFormat.printer()
                .preservingProtoFieldNames()
                .printingEnumsAsInts()
                .omittingInsignificantWhitespace()
                .print(SampleConsents.minimal());

        assertEquals("{\"consent_id\":\"con-1\",\"status\":2,\"permissions\":[1]}", json);
    }

    @Test
    void sortMapKeysForStableOutput() throws Exception {
        Consent consent = Consent.newBuilder().putMetadata("b", "2").putMetadata("a", "1").build();
        JsonFormat.Printer compact = JsonFormat.printer().omittingInsignificantWhitespace();

        assertEquals("{\"metadata\":{\"b\":\"2\",\"a\":\"1\"}}", compact.print(consent));                 // insertion order
        assertEquals("{\"metadata\":{\"a\":\"1\",\"b\":\"2\"}}", compact.sortingMapKeys().print(consent)); // sorted
    }

    @Test
    void optionsReturnANewPrinter() throws Exception {
        JsonFormat.Printer base = JsonFormat.printer();

        JsonFormat.Printer compact = base.omittingInsignificantWhitespace();

        assertTrue(base.print(SampleConsents.minimal()).contains("\n"));   // the original is unchanged
        assertFalse(compact.print(SampleConsents.minimal()).contains("\n"));
    }
}
