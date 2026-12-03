package com.mdtl.appforge.booking.service;

public interface ReminderService {

    /** Sends booking.reminder for every confirmed booking that is due and not yet reminded; returns the count. */
    int sendDueReminders();
}
