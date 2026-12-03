package com.mdtl.appforge.booking.scheduler;

import com.mdtl.appforge.booking.service.ReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every 5 minutes (appforge.booking.reminders.interval-ms) when appforge.booking.reminders.enabled=true. */
@Component
@ConditionalOnProperty(name = "appforge.booking.reminders.enabled", havingValue = "true")
public class ReminderJob {

    private static final Logger log = LoggerFactory.getLogger(ReminderJob.class);

    private final ReminderService reminderService;

    public ReminderJob(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(fixedDelayString = "${appforge.booking.reminders.interval-ms:300000}", initialDelay = 60000)
    public void run() {
        try {
            int sent = reminderService.sendDueReminders();
            if (sent > 0) {
                log.info("Sent {} booking reminder(s)", sent);
            }
        } catch (RuntimeException e) {
            log.warn("Booking reminder run failed: {}", e.getMessage());
        }
    }
}
