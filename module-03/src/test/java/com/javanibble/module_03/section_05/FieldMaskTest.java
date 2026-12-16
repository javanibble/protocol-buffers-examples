package com.javanibble.module_03.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.protobuf.FieldMask;
import com.google.protobuf.util.FieldMaskUtil;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.PartialUpdates;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.PostalAddress;
import com.javanibble.customers.v1.UpdateProfileRequest;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.5 lab – {@code google.protobuf.FieldMask}: say which fields an update touches.
 * <ul>
 *   <li>A mask is a list of field paths in the schema's names: {@code display_name}, {@code postal.city}.</li>
 *   <li>{@code FieldMaskUtil} (protobuf-java-util) builds, checks and applies masks.</li>
 *   <li>Fields outside the mask are never touched; a masked field that is empty in the request is cleared.</li>
 * </ul>
 * A mask makes "clear this field" possible without {@code optional}, and keeps old clients from wiping fields
 * they don't know about.
 */
class FieldMaskTest {

    private static UpdateProfileRequest request(CustomerProfile changes, String... paths) {
        return UpdateProfileRequest.newBuilder()
                .setProfile(changes)
                .setUpdateMask(FieldMaskUtil.fromStringList(List.of(paths)))
                .build();
    }

    @Test
    void onlyMaskedFieldsChange() {
        CustomerProfile changes = CustomerProfile.newBuilder()
                .setDisplayName("Anna van Dijk")
                .setFailedLoginCount(99)                                   // not in the mask: ignored
                .build();

        CustomerProfile updated = PartialUpdates.apply(TestProfiles.anna(), request(changes, "display_name"));

        assertEquals("Anna van Dijk", updated.getDisplayName());
        assertEquals(3, updated.getFailedLoginCount());
    }

    @Test
    void aMaskedEmptyFieldIsCleared() {
        CustomerProfile changes = CustomerProfile.getDefaultInstance();    // marketing_opt_in = false

        CustomerProfile updated = PartialUpdates.apply(TestProfiles.anna(), request(changes, "marketing_opt_in"));

        assertFalse(updated.getMarketingOptIn());                          // what mergeFrom could not do (Section 1)
    }

    @Test
    void pathsCanReachIntoNestedMessages() {
        CustomerProfile current = TestProfiles.anna().toBuilder()
                .setPostal(PostalAddress.newBuilder().setStreet("Oudegracht 1").setCity("Utrecht"))
                .build();
        CustomerProfile changes = CustomerProfile.newBuilder()
                .setPostal(PostalAddress.newBuilder().setCity("Amsterdam"))
                .build();

        CustomerProfile updated = PartialUpdates.apply(current, request(changes, "postal.city"));

        assertEquals("Amsterdam", updated.getPostal().getCity());
        assertEquals("Oudegracht 1", updated.getPostal().getStreet());     // only the city was in the mask
    }

    @Test
    void validatePathsAgainstTheSchema() {
        assertTrue(FieldMaskUtil.isValid(CustomerProfile.class, FieldMaskUtil.fromString("display_name,postal.city")));
        assertFalse(FieldMaskUtil.isValid(CustomerProfile.class, FieldMaskUtil.fromString("displayName")));
    }

    @Test
    void anUnknownPathIsRejectedAndNothingChanges() {
        CustomerProfile current = TestProfiles.anna();

        var e = assertThrows(IllegalArgumentException.class, () -> PartialUpdates.apply(current,
                request(CustomerProfile.newBuilder().setDisplayName("X").build(), "display_name", "nick_name")));

        assertEquals("update_mask has an unknown path: [display_name, nick_name]", e.getMessage());
        assertEquals("Anna de Vries", current.getDisplayName());
    }

    @Test
    void theCustomerIdIsImmutable() {
        var e = assertThrows(IllegalArgumentException.class, () -> PartialUpdates.apply(TestProfiles.anna(),
                request(CustomerProfile.newBuilder().setCustomerId("cus-9999").build(), "customer_id")));

        assertEquals("customer_id cannot be changed", e.getMessage());
    }

    @Test
    void masksHaveAStringForm() {
        FieldMask mask = FieldMaskUtil.fromStringList(List.of("display_name", "postal.city"));

        assertEquals("display_name,postal.city", FieldMaskUtil.toString(mask));
        assertEquals("displayName,postal.city", FieldMaskUtil.toJsonString(mask));    // JSON uses lowerCamelCase
    }
}
