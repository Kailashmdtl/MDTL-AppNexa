package com.mdtl.appforge.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One weekly-hours window of a staff member: day MON..SUN, "HH:mm" to "HH:mm" in the staff timezone. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WorkingHours {

    @Column(name = "day_of_week", nullable = false, length = 3)
    private String dayOfWeek;

    @Column(name = "from_time", nullable = false, length = 5)
    private String fromTime;

    @Column(name = "to_time", nullable = false, length = 5)
    private String toTime;
}
