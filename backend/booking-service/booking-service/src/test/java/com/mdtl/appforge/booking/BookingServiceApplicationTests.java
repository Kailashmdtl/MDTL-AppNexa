package com.mdtl.appforge.booking;

import com.mdtl.appforge.booking.availability.AvailabilityEngine;
import com.mdtl.appforge.booking.scheduler.ReminderJob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BookingServiceApplicationTests {

    @Autowired
    ApplicationContext context;

    @Test
    void contextLoadsWithRemindersOffByDefault() {
        assertThat(context.getBean(AvailabilityEngine.class)).isNotNull();
        assertThat(context.getBeansOfType(ReminderJob.class)).isEmpty();
    }
}
