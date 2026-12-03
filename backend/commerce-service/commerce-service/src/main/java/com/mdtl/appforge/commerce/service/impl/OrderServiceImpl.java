package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.constants.CommerceEnums.OrderStatus;
import com.mdtl.appforge.commerce.dto.request.OrderStatusRequest;
import com.mdtl.appforge.commerce.dto.response.OrderResponse;
import com.mdtl.appforge.commerce.dto.response.PageResponse;
import com.mdtl.appforge.commerce.entity.OrderEntity;
import com.mdtl.appforge.commerce.entity.OrderItemEntity;
import com.mdtl.appforge.commerce.entity.ProductEntity;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.OrderRepository;
import com.mdtl.appforge.commerce.repository.ProductRepository;
import com.mdtl.appforge.commerce.security.CurrentUser;
import com.mdtl.appforge.commerce.security.MemberTokenVerifier;
import com.mdtl.appforge.commerce.service.OrderPaidEvent;
import com.mdtl.appforge.commerce.service.OrderService;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository repository;
    private final ProductRepository products;
    private final StoreSettingsService stores;
    private final MemberTokenVerifier memberTokens;
    private final ApplicationEventPublisher events;
    private final CommerceMapper mapper;
    private final CurrentUser currentUser;

    public OrderServiceImpl(OrderRepository repository, ProductRepository products, StoreSettingsService stores,
                            MemberTokenVerifier memberTokens, ApplicationEventPublisher events,
                            CommerceMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.products = products;
        this.stores = stores;
        this.memberTokens = memberTokens;
        this.events = events;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional
    public PageResponse<OrderResponse> list(String tenantId, Long appId, String status, String search,
                                            LocalDate from, LocalDate to, int page, int size) {
        stores.requireStore(tenantId, appId);
        Specification<OrderEntity> spec = (root, query, cb) -> {
            List<Predicate> and = new ArrayList<>();
            and.add(cb.equal(root.get("tenantId"), tenantId));
            and.add(cb.equal(root.get("appId"), appId));
            if (status != null && !status.isBlank()) {
                and.add(cb.equal(root.get("status"), status.trim().toUpperCase(Locale.ROOT)));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + ProductServiceImpl.escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
                and.add(cb.or(cb.like(cb.lower(root.get("orderNumber")), like, '\\'),
                        cb.like(cb.lower(root.get("customerEmail")), like, '\\'),
                        cb.like(cb.lower(root.get("customerName")), like, '\\')));
            }
            if (from != null) {
                and.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            if (to != null) {
                and.add(cb.lessThan(root.get("createdAt"),
                        to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            return cb.and(and.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(repository.findAll(spec, pageable), mapper::toResponse);
    }

    @Override
    @Transactional
    public OrderResponse get(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        return mapper.toResponse(find(tenantId, appId, id));
    }

    @Override
    @Transactional
    public OrderResponse changeStatus(String tenantId, Long appId, Long id, OrderStatusRequest request) {
        stores.requireStore(tenantId, appId);
        OrderEntity order = find(tenantId, appId, id);
        OrderStatus from = OrderStatus.valueOf(order.getStatus());
        OrderStatus to = OrderStatus.valueOf(request.status());
        if (!from.canMoveTo(to)) {
            throw new BusinessRuleException("Cannot change order status from " + from + " to " + to);
        }
        if (to.releasesStock()) {
            restock(order);
        }
        if (to == OrderStatus.PAID) {
            order.setPaidAt(Instant.now());
            events.publishEvent(new OrderPaidEvent(tenantId, appId, order.getId(), order.getOrderNumber(),
                    order.getTotal(), order.getCurrency(), order.getCustomerEmail()));
        }
        order.moveTo(to.name(), "Changed by " + currentUser.id());
        order.setUpdatedAt(Instant.now());
        order.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.saveAndFlush(order));
    }

    /** Returns reserved stock of tracked products (deleted products/variants are skipped). */
    private void restock(OrderEntity order) {
        for (OrderItemEntity item : order.getItems()) {
            ProductEntity p = products.findByIdAndAppId(item.getProductId(), order.getAppId()).orElse(null);
            if (p == null || !p.isTrackInventory()) {
                continue;
            }
            if (item.getVariantId() != null) {
                p.getVariants().stream().filter(v -> v.getId().equals(item.getVariantId())).findFirst()
                        .ifPresent(v -> v.setStock(v.getStock() + item.getQuantity()));
            } else {
                p.setStock(p.getStock() + item.getQuantity());
            }
        }
        products.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse publicLookup(Long appId, String orderNumber, String email) {
        return repository.findByAppIdAndOrderNumber(appId, orderNumber)
                .filter(o -> email != null && o.getCustomerEmail().equalsIgnoreCase(email.trim()))
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> myOrders(Long appId, String memberToken, int page, int size) {
        Long memberId = memberTokens.verify(memberToken, appId).memberId();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(repository.findByAppIdAndMemberId(appId, memberId, pageable), mapper::toResponse);
    }

    private OrderEntity find(String tenantId, Long appId, Long id) {
        return repository.findByIdAndTenantIdAndAppId(id, tenantId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }
}
