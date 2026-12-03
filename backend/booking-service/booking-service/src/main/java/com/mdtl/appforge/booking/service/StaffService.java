package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.dto.request.StaffRequest;
import com.mdtl.appforge.booking.dto.request.TimeOffRequest;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.dto.response.TimeOffResponse;

import java.util.List;

/** Admin CRUD of staff members and their time off. */
public interface StaffService {

    List<StaffResponse> list(String tenantId, Long appId);

    StaffResponse get(String tenantId, Long appId, Long id);

    StaffResponse create(String tenantId, Long appId, StaffRequest request);

    StaffResponse update(String tenantId, Long appId, Long id, StaffRequest request);

    void delete(String tenantId, Long appId, Long id);

    List<TimeOffResponse> listTimeOff(String tenantId, Long appId, Long staffId);

    TimeOffResponse createTimeOff(String tenantId, Long appId, Long staffId, TimeOffRequest request);

    TimeOffResponse updateTimeOff(String tenantId, Long appId, Long staffId, Long id, TimeOffRequest request);

    void deleteTimeOff(String tenantId, Long appId, Long staffId, Long id);
}
