package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.constants.CommerceEnums.OrderStatus;
import org.junit.jupiter.api.Test;

import static com.mdtl.appforge.commerce.constants.CommerceEnums.OrderStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusMachineTest {

    @Test
    void happyPath() {
        assertThat(PENDING.canMoveTo(PAID)).isTrue();
        assertThat(PAID.canMoveTo(FULFILLED)).isTrue();
        assertThat(FULFILLED.canMoveTo(DELIVERED)).isTrue();
    }

    @Test
    void cancelAndRefundOnlyFromPendingOrPaid() {
        for (OrderStatus s : OrderStatus.values()) {
            boolean allowed = s == PENDING || s == PAID;
            assertThat(s.canMoveTo(CANCELLED)).as(s + "->CANCELLED").isEqualTo(allowed);
            assertThat(s.canMoveTo(REFUNDED)).as(s + "->REFUNDED").isEqualTo(allowed);
        }
    }

    @Test
    void invalidMovesAreRejected() {
        assertThat(PENDING.canMoveTo(FULFILLED)).isFalse();
        assertThat(PENDING.canMoveTo(DELIVERED)).isFalse();
        assertThat(PAID.canMoveTo(PENDING)).isFalse();
        assertThat(DELIVERED.canMoveTo(PAID)).isFalse();
        assertThat(CANCELLED.canMoveTo(PAID)).isFalse();
        assertThat(PAID.canMoveTo(PAID)).isFalse();
        assertThat(PAID.canMoveTo(null)).isFalse();
    }

    @Test
    void onlyCancelAndRefundReleaseStock() {
        assertThat(CANCELLED.releasesStock()).isTrue();
        assertThat(REFUNDED.releasesStock()).isTrue();
        assertThat(DELIVERED.releasesStock()).isFalse();
    }
}
