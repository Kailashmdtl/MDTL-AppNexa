package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.OrderStatusRequest;
import com.mdtl.appforge.commerce.dto.response.OrderResponse;
import com.mdtl.appforge.commerce.dto.response.PageResponse;

import java.time.LocalDate;

public interface OrderService {

    PageResponse<OrderResponse> list(String tenantId, Long appId, String status, String search, LocalDate from,
                                     LocalDate to, int page, int size);

    OrderResponse get(String tenantId, Long appId, Long id);

    /** Applies the order state machine; invalid moves are 422. CANCELLED/REFUNDED return the stock. */
    OrderResponse changeStatus(String tenantId, Long appId, Long id, OrderStatusRequest request);

    /** Public lookup; 404 unless the email matches the order (case-insensitive). */
    OrderResponse publicLookup(Long appId, String orderNumber, String email);

    PageResponse<OrderResponse> myOrders(Long appId, String memberToken, int page, int size);
}
