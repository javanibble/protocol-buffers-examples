package com.javanibble.customers;

import java.util.Objects;
import java.util.Set;

import com.google.protobuf.FieldMask;
import com.google.protobuf.util.FieldMaskUtil;

import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.UpdateProfileRequest;

/**
 * Applies an {@link UpdateProfileRequest}: only the paths in its {@code update_mask} are copied.
 * <p>
 * A {@code FieldMask} says which fields to change, so a field in the mask but empty in the request <em>clears</em> the
 * field, while a field outside the mask is never touched, whatever its value (Module 3.5). Invalid paths and the
 * immutable {@code customer_id} are rejected before anything is changed.
 */
public final class PartialUpdates {

    private static final Set<String> IMMUTABLE_PATHS = Set.of("customer_id");

    private static final FieldMaskUtil.MergeOptions REPLACE = new FieldMaskUtil.MergeOptions()
            .setReplaceMessageFields(true)          // "postal" in the mask replaces the whole address
            .setReplacePrimitiveFields(true);       // a masked field that is empty in the request is cleared

    private PartialUpdates() {
    }

    public static CustomerProfile apply(CustomerProfile current, UpdateProfileRequest request) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(request, "request");
        FieldMask mask = request.getUpdateMask();
        if (mask.getPathsCount() == 0) {
            throw new IllegalArgumentException("update_mask must name at least one field");
        }
        if (!FieldMaskUtil.isValid(CustomerProfile.class, mask)) {
            throw new IllegalArgumentException("update_mask has an unknown path: " + mask.getPathsList());
        }
        for (String path : mask.getPathsList()) {
            if (IMMUTABLE_PATHS.contains(path)) {
                throw new IllegalArgumentException(path + " cannot be changed");
            }
        }
        CustomerProfile.Builder builder = current.toBuilder();
        FieldMaskUtil.merge(mask, request.getProfile(), builder, REPLACE);
        return builder.build();
    }
}
