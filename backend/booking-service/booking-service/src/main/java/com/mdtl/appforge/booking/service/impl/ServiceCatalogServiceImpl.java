package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.constants.LocationType;
import com.mdtl.appforge.booking.dto.request.ServiceRequest;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.exception.DuplicateResourceException;
import com.mdtl.appforge.booking.exception.InvalidRequestException;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.mapper.BookingMapper;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.service.ServiceCatalogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ServiceCatalogServiceImpl implements ServiceCatalogService {

    private final ServiceRepository repository;
    private final StaffRepository staffRepository;

    public ServiceCatalogServiceImpl(ServiceRepository repository, StaffRepository staffRepository) {
        this.repository = repository;
        this.staffRepository = staffRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceResponse> list(String tenantId, Long appId) {
        return repository.findAllByApplicationIdOrderByNameAsc(appId).stream()
                .filter(s -> tenantId.equals(s.getTenantId())).map(BookingMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse get(String tenantId, Long appId, Long id) {
        return BookingMapper.toResponse(load(tenantId, appId, id));
    }

    @Override
    @Transactional
    public ServiceResponse create(String tenantId, Long appId, ServiceRequest request) {
        ServiceEntity e = new ServiceEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(appId);
        apply(e, request);
        if (repository.existsByApplicationIdAndSlug(appId, e.getSlug())) {
            throw new DuplicateResourceException("A service with slug '" + e.getSlug() + "' already exists");
        }
        return BookingMapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional
    public ServiceResponse update(String tenantId, Long appId, Long id, ServiceRequest request) {
        ServiceEntity e = load(tenantId, appId, id);
        apply(e, request);
        if (repository.existsByApplicationIdAndSlugAndIdNot(appId, e.getSlug(), id)) {
            throw new DuplicateResourceException("A service with slug '" + e.getSlug() + "' already exists");
        }
        return BookingMapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional
    public void delete(String tenantId, Long appId, Long id) {
        repository.delete(load(tenantId, appId, id));
        repository.flush();
    }

    private ServiceEntity load(String tenantId, Long appId, Long id) {
        return repository.findByIdAndApplicationId(id, appId).filter(s -> tenantId.equals(s.getTenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Service", id));
    }

    private void apply(ServiceEntity e, ServiceRequest r) {
        e.setName(r.name().trim());
        String slug = r.slug() == null || r.slug().isBlank() ? slugify(r.name()) : r.slug();
        if (slug.isEmpty()) {
            throw new InvalidRequestException("Cannot derive a slug from the name; send 'slug'");
        }
        e.setSlug(slug);
        e.setDescription(r.description());
        e.setDurationMinutes(r.durationMinutes());
        e.setBufferMinutes(r.bufferMinutes() == null ? 0 : r.bufferMinutes());
        e.setPrice(r.price() == null ? BigDecimal.ZERO.setScale(2) : r.price().setScale(2, RoundingMode.HALF_UP));
        e.setCurrency(r.currency() == null ? "INR" : r.currency());
        e.setCapacity(r.capacity() == null ? 1 : r.capacity());
        e.setActive(r.active() == null || r.active());
        e.setLocationType(r.locationType() == null ? LocationType.ONSITE : r.locationType());
        e.setLocation(r.location());
        Set<Long> staffIds = new LinkedHashSet<>(r.staffIds() == null ? List.of() : r.staffIds());
        staffIds.remove(null);
        if (!staffIds.isEmpty()
                && staffRepository.findAllByApplicationIdAndIdIn(e.getApplicationId(), staffIds).size() != staffIds.size()) {
            throw new InvalidRequestException("staffIds contains staff that do not belong to this application");
        }
        e.getStaffIds().clear();
        e.getStaffIds().addAll(staffIds);
    }

    static String slugify(String name) {
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        return s.length() > 150 ? s.substring(0, 150).replaceAll("-+$", "") : s;
    }
}
