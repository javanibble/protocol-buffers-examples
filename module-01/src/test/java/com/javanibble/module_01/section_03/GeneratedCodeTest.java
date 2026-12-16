package com.javanibble.module_01.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.Message;
import org.junit.jupiter.api.Test;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountOrBuilder;
import com.javanibble.accounts.v1.AccountProto;
import com.javanibble.accounts.v1.AccountType;
import com.javanibble.module_01.support.TestAccounts;

/**
 * Module 1.3 – what protoc generates from {@code account.proto}, and the options that shape it.
 * <ul>
 *   <li>{@code package} names the schema ({@code javanibble.accounts.v1}); {@code java_package} names the Java code.</li>
 *   <li>{@code java_multiple_files = true} gives one top-level class per message and enum.</li>
 *   <li>{@code java_outer_classname} names the class that holds the file's descriptor.</li>
 *   <li>{@code snake_case} field names become {@code camelCase} accessors and {@code _FIELD_NUMBER} constants.</li>
 * </ul>
 * Open {@code target/generated-sources/protobuf} to read the generated code; never edit it.
 */
class GeneratedCodeTest {

    @Test
    void protoPackageAndJavaPackageAreDifferentThings() {
        assertEquals("com.javanibble.accounts.v1", Account.class.getPackageName());          // java_package
        assertEquals("javanibble.accounts.v1.Account", Account.getDescriptor().getFullName()); // package + name
    }

    @Test
    void multipleFilesGivesTopLevelClasses() {
        assertNull(Account.class.getEnclosingClass());          // not nested inside AccountProto
        assertNull(AccountType.class.getEnclosingClass());
    }

    @Test
    void theOuterClassHoldsTheFileDescriptor() {
        assertEquals("accounts/v1/account.proto", AccountProto.getDescriptor().getName());
        assertSame(AccountProto.getDescriptor(), Account.getDescriptor().getFile());
    }

    @Test
    void snakeCaseBecomesCamelCase() throws Exception {
        assertEquals("getOwnerName", Account.class.getMethod("getOwnerName").getName());   // owner_name
        assertEquals(3, Account.OWNER_NAME_FIELD_NUMBER);                                   // = 3 in the schema
        assertEquals(6, Account.BALANCE_CENTS_FIELD_NUMBER);
    }

    @Test
    void messagesAndBuildersShareAnOrBuilderInterface() {
        Account account = TestAccounts.anna();
        Account.Builder builder = account.toBuilder();

        // code that only reads can accept either one
        assertEquals("acc-1001", idOf(account));
        assertEquals("acc-1001", idOf(builder));
    }

    private static String idOf(AccountOrBuilder accountOrBuilder) {
        return accountOrBuilder.getId();
    }

    @Test
    void everyMessageIsAProtobufMessage() {
        Account account = TestAccounts.anna();

        assertInstanceOf(GeneratedMessage.class, account);     // the base class of all generated messages
        assertInstanceOf(Message.class, account);              // the interface generic code works with (Module 8)
    }

    @Test
    void enumsAreJavaEnumsWithAnExtraValue() {
        assertTrue(Arrays.asList(AccountType.values()).contains(AccountType.UNRECOGNIZED));  // not in the schema
        assertEquals(2, AccountType.ACCOUNT_TYPE_SAVINGS.getNumber());
        assertEquals(AccountType.ACCOUNT_TYPE_SAVINGS, AccountType.forNumber(2));
    }

    @Test
    void theParserIsAStaticSingleton() throws Exception {
        byte[] bytes = TestAccounts.anna().toByteArray();

        // parseFrom(bytes) is a shortcut for parser().parseFrom(bytes)
        assertEquals(Account.parseFrom(bytes), Account.parser().parseFrom(bytes));
        assertSame(Account.parser(), Account.parser());
    }
}
