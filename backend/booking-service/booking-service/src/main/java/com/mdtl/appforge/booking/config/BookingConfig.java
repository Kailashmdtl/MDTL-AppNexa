package com.mdtl.appforge.booking.config;

import com.mdtl.appforge.booking.availability.AvailabilityEngine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
public class BookingConfig {

    /** Injectable clock (tests replace it with a fixed one). */
    @Bean
    @ConditionalOnMissingBean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    AvailabilityEngine availabilityEngine(Clock clock) {
        return new AvailabilityEngine(clock);
    }

    /** Scheduling is only switched on together with the reminder job. */
    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "appforge.booking.reminders.enabled", havingValue = "true")
    static class SchedulingConfig {
    }
}
