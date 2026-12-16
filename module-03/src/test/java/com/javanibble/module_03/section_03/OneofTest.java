package com.javanibble.module_03.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;

import org.junit.jupiter.api.Test;

import com.javanibble.customers.ContactRouter;
import com.javanibble.customers.NoContactException;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.PostalAddress;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.3 lab – {@code oneof}: at most one of several fields is set.
 * <ul>
 *   <li>Setting one member clears the others: the last setter wins.</li>
 *   <li>{@code getContactCase()} says which member is set, or {@code CONTACT_NOT_SET}.</li>
 *   <li>Every member has explicit presence, so {@code hasEmail()} exists even for a string.</li>
 *   <li>{@code clearContact()} clears whichever member is set.</li>
 * </ul>
 * A oneof cannot hold a {@code repeated} or {@code map} field; wrap them in a message if you need that.
 */
class OneofTest {

    @Test
    void theLastSetterWins() {
        CustomerProfile profile = CustomerProfile.newBuilder()
                .setEmail("anna@example.com")
                .setPhone("+31612345678")                                   // replaces the email
                .build();

        assertEquals(CustomerProfile.ContactCase.PHONE, profile.getContactCase());
        assertFalse(profile.hasEmail());
        assertEquals("", profile.getEmail());                               // back to the default
    }

    @Test
    void routeOnTheCase() {
        CustomerProfile byEmail = TestProfiles.anna();
        CustomerProfile byPhone = byEmail.toBuilder().setPhone("+31612345678").build();
        CustomerProfile byPost = byEmail.toBuilder()
                .setPostal(PostalAddress.newBuilder().setCity("Utrecht"))
                .build();

        assertEquals("email:anna@example.com", ContactRouter.channelFor(byEmail));
        assertEquals("sms:+31612345678", ContactRouter.channelFor(byPhone));
        assertEquals("post:Utrecht", ContactRouter.channelFor(byPost));
    }

    @Test
    void noContactIsAnError() {
        CustomerProfile none = TestProfiles.anna().toBuilder().clearContact().build();

        var e = assertThrows(NoContactException.class, () -> ContactRouter.channelFor(none));

        assertEquals(CustomerProfile.ContactCase.CONTACT_NOT_SET, none.getContactCase());
        assertEquals("cus-1001", e.customerId());
    }

    @Test
    void anEmptyStringMemberIsStillSet() {
        CustomerProfile profile = CustomerProfile.newBuilder().setEmail("").build();

        assertTrue(profile.hasEmail());                                       // oneof members have presence
        assertEquals(CustomerProfile.ContactCase.EMAIL, profile.getContactCase());
    }

    @Test
    void onTheWireTheLastMemberWins() throws Exception {
        byte[] email = CustomerProfile.newBuilder().setEmail("anna@example.com").build().toByteArray();
        byte[] phone = CustomerProfile.newBuilder().setPhone("+31612345678").build().toByteArray();
        var both = new ByteArrayOutputStream();
        both.write(email);
        both.write(phone);                                                    // two members in one message

        CustomerProfile parsed = CustomerProfile.parseFrom(both.toByteArray());

        assertEquals(CustomerProfile.ContactCase.PHONE, parsed.getContactCase());
    }

    @Test
    void theOneofIsInTheDescriptor() {
        var descriptor = CustomerProfile.getDescriptor();
        var contact = descriptor.getRealOneofs().getFirst();

        assertEquals("contact", contact.getName());
        assertEquals(3, contact.getFieldCount());
        assertEquals(1, descriptor.getRealOneofs().size());
        assertEquals(3, descriptor.getOneofs().size());          // plus _daily_limit_cents and _nickname (Section 2)
    }
}
