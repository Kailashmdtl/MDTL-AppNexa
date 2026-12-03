package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.dto.response.PublicServiceResponse;
import com.mdtl.appforge.booking.dto.response.SlotResponse;

import java.time.LocalDate;
import java.util.List;

/** Public reads: active services and their free slots. */
public interface PublicCatalogService {

    List<PublicServiceResponse> listServices(Long appId);

    PublicServiceResponse getService(Long appId, String slug);

    /** Free slots for [from, to] (each date in the staff timezone), at most 31 days. */
    List<SlotResponse> availability(Long appId, String slug, LocalDate from, LocalDate to, Long staffId);
}
