package com.mdtl.appforge.booking.controller;

import com.mdtl.appforge.booking.constants.ApiPaths;
import com.mdtl.appforge.booking.dto.request.ServiceRequest;
import com.mdtl.appforge.booking.dto.request.SettingsRequest;
import com.mdtl.appforge.booking.dto.request.StaffRequest;
import com.mdtl.appforge.booking.dto.request.TimeOffRequest;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;
import com.mdtl.appforge.booking.dto.response.SettingsResponse;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.dto.response.TimeOffResponse;
import com.mdtl.appforge.booking.service.ServiceCatalogService;
import com.mdtl.appforge.booking.service.SettingsService;
import com.mdtl.appforge.booking.service.StaffService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Admin: services, staff, time off and settings of one application. */
@RestController
@RequestMapping(ApiPaths.ADMIN)
@Tag(name = "Booking admin: catalog")
public class CatalogAdminController {

    private final ServiceCatalogService services;
    private final StaffService staff;
    private final SettingsService settings;

    public CatalogAdminController(ServiceCatalogService services, StaffService staff, SettingsService settings) {
        this.services = services;
        this.staff = staff;
        this.settings = settings;
    }

    // ---- services ----

    @GetMapping("/services")
    public List<ServiceResponse> listServices(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return services.list(tenantId, appId);
    }

    @GetMapping("/services/{id}")
    public ServiceResponse getService(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return services.get(tenantId, appId, id);
    }

    @PostMapping("/services")
    public ResponseEntity<ServiceResponse> createService(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody ServiceRequest request) {
        ServiceResponse r = services.create(tenantId, appId, request);
        return ResponseEntity.created(URI.create("/api/v1/booking/apps/" + appId + "/services/" + r.id())).body(r);
    }

    @PutMapping("/services/{id}")
    public ServiceResponse updateService(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return services.update(tenantId, appId, id, request);
    }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        services.delete(tenantId, appId, id);
    }

    // ---- staff ----

    @GetMapping("/staff")
    public List<StaffResponse> listStaff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return staff.list(tenantId, appId);
    }

    @GetMapping("/staff/{id}")
    public StaffResponse getStaff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return staff.get(tenantId, appId, id);
    }

    @PostMapping("/staff")
    public ResponseEntity<StaffResponse> createStaff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody StaffRequest request) {
        StaffResponse r = staff.create(tenantId, appId, request);
        return ResponseEntity.created(URI.create("/api/v1/booking/apps/" + appId + "/staff/" + r.id())).body(r);
    }

    @PutMapping("/staff/{id}")
    public StaffResponse updateStaff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody StaffRequest request) {
        return staff.update(tenantId, appId, id, request);
    }

    @DeleteMapping("/staff/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStaff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        staff.delete(tenantId, appId, id);
    }

    // ---- time off ----

    @GetMapping("/staff/{staffId}/time-off")
    public List<TimeOffResponse> listTimeOff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long staffId) {
        return staff.listTimeOff(tenantId, appId, staffId);
    }

    @PostMapping("/staff/{staffId}/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffResponse createTimeOff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long staffId, @Valid @RequestBody TimeOffRequest request) {
        return staff.createTimeOff(tenantId, appId, staffId, request);
    }

    @PutMapping("/staff/{staffId}/time-off/{id}")
    public TimeOffResponse updateTimeOff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long staffId, @PathVariable Long id,
            @Valid @RequestBody TimeOffRequest request) {
        return staff.updateTimeOff(tenantId, appId, staffId, id, request);
    }

    @DeleteMapping("/staff/{staffId}/time-off/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTimeOff(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long staffId, @PathVariable Long id) {
        staff.deleteTimeOff(tenantId, appId, staffId, id);
    }

    // ---- settings ----

    @GetMapping("/settings")
    public SettingsResponse getSettings(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return settings.get(tenantId, appId);
    }

    @PutMapping("/settings")
    public SettingsResponse updateSettings(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody SettingsRequest request) {
        return settings.update(tenantId, appId, request);
    }
}
