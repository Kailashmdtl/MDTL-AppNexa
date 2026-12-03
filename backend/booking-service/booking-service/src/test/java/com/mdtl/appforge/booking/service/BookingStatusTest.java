package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.constants.BookingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.mdtl.appforge.booking.constants.BookingStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class BookingStatusTest {

    @ParameterizedTest
    @CsvSource({
            "PENDING,CONFIRMED,true", "PENDING,CANCELLED,true", "PENDING,COMPLETED,false", "PENDING,NO_SHOW,false",
            "CONFIRMED,CANCELLED,true", "CONFIRMED,COMPLETED,true", "CONFIRMED,NO_SHOW,true",
            "CONFIRMED,PENDING,false", "CANCELLED,CONFIRMED,false", "CANCELLED,PENDING,false",
            "COMPLETED,CANCELLED,false", "NO_SHOW,COMPLETED,false", "CONFIRMED,CONFIRMED,false"
    })
    void transitions(BookingStatus from, BookingStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void onlyPendingAndConfirmedOccupySlots() {
        assertThat(PENDING.isActive()).isTrue();
        assertThat(CONFIRMED.isActive()).isTrue();
        assertThat(CANCELLED.isActive()).isFalse();
        assertThat(COMPLETED.isActive()).isFalse();
        assertThat(NO_SHOW.isActive()).isFalse();
        assertThat(CONFIRMED.canTransitionTo(null)).isFalse();
    }
}
