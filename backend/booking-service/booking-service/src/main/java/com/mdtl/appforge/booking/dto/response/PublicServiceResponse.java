package com.mdtl.appforge.booking.dto.response;

import com.mdtl.appforge.booking.constants.LocationType;

import java.math.BigDecimal;
import java.util.List;

/** Public view of an active service: no staff emails, no internal fields. */
public record PublicServiceResponse(Long id, String name, String slug, String description, int durationMinutes,
                                    BigDecimal price, String currency, int capacity, LocationType locationType,
                                    String location, List<StaffRef> staff) {

    public record StaffRef(Long id, String name) {
    }
}
