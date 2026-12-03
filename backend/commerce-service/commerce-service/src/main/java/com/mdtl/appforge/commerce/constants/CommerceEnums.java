package com.mdtl.appforge.commerce.constants;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Status and type values of the store domain (stored as strings). */
public final class CommerceEnums {

    public enum ProductStatus { DRAFT, ACTIVE, ARCHIVED }

    public enum CouponType { PERCENT, FIXED }

    public enum CartStatus { OPEN, CHECKED_OUT }

    /**
     * Order state machine: PENDING -> PAID -> FULFILLED -> DELIVERED; CANCELLED and REFUNDED are allowed from
     * PENDING or PAID. DELIVERED, CANCELLED and REFUNDED are terminal.
     */
    public enum OrderStatus {
        PENDING, PAID, FULFILLED, DELIVERED, CANCELLED, REFUNDED;

        private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
                PENDING, EnumSet.of(PAID, CANCELLED, REFUNDED),
                PAID, EnumSet.of(FULFILLED, CANCELLED, REFUNDED),
                FULFILLED, EnumSet.of(DELIVERED),
                DELIVERED, EnumSet.noneOf(OrderStatus.class),
                CANCELLED, EnumSet.noneOf(OrderStatus.class),
                REFUNDED, EnumSet.noneOf(OrderStatus.class));

        public boolean canMoveTo(OrderStatus target) {
            return target != null && NEXT.get(this).contains(target);
        }

        /** True when moving here returns the reserved stock (the goods never left). */
        public boolean releasesStock() {
            return this == CANCELLED || this == REFUNDED;
        }
    }

    private CommerceEnums() {
    }
}
