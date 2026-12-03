package com.mdtl.appforge.commerce.mapper;

import com.mdtl.appforge.commerce.dto.response.*;
import com.mdtl.appforge.commerce.entity.*;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Entity to DTO mapping and the JSON columns (images, options, option values). */
@Component
public class CommerceMapper {

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {
    };
    private static final TypeReference<List<ProductResponse.Option>> OPTIONS = new TypeReference<>() {
    };
    private static final TypeReference<LinkedHashMap<String, String>> STRING_MAP = new TypeReference<>() {
    };

    private final JsonMapper json = JsonMapper.builder().build();

    public String write(Object value) {
        if (value == null) {
            return null;
        }
        return json.writeValueAsString(value);
    }

    public List<String> strings(String raw) {
        return read(raw, STRINGS, List.of());
    }

    public List<ProductResponse.Option> options(String raw) {
        return read(raw, OPTIONS, List.of());
    }

    public Map<String, String> stringMap(String raw) {
        return read(raw, STRING_MAP, Map.of());
    }

    private <T> T read(String raw, TypeReference<? extends T> type, T fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return json.readValue(raw, type);
        } catch (JacksonException e) {
            return fallback;
        }
    }

    public ProductResponse toResponse(ProductEntity p) {
        List<ProductResponse.Variant> variants = p.getVariants().stream()
                .map(v -> new ProductResponse.Variant(v.getId(), v.getSku(), stringMap(v.getOptionValuesJson()),
                        v.getPrice(), v.getStock()))
                .toList();
        boolean inStock = !p.isTrackInventory()
                || (variants.isEmpty() ? p.getStock() > 0 : variants.stream().anyMatch(v -> v.stock() > 0));
        return new ProductResponse(p.getId(), p.getAppId(), p.getName(), p.getSlug(), p.getDescription(),
                strings(p.getImagesJson()), p.getPrice(), p.getCompareAtPrice(), p.getCurrency(), p.getSku(),
                p.isTrackInventory(), p.getStock(), inStock, p.getStatus(), new ArrayList<>(p.getCategoryIds()),
                options(p.getOptionsJson()), variants, p.getCreatedAt(), p.getUpdatedAt(), p.getVersion());
    }

    public CategoryResponse toResponse(CategoryEntity c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getParentId());
    }

    public CouponResponse toResponse(CouponEntity c) {
        return new CouponResponse(c.getId(), c.getCode(), c.getType(), c.getValue(), c.getMinOrder(),
                c.getStartsAt(), c.getEndsAt(), c.getUsageLimit(), c.getUsedCount(), c.isActive(),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    public SettingsResponse toResponse(StoreSettingsEntity s) {
        return new SettingsResponse(s.getAppId(), s.getCurrency(), s.getTaxPercent(), s.getShippingFee(),
                s.getFreeShippingOver(), s.getUpdatedAt());
    }

    public OrderResponse toResponse(OrderEntity o) {
        List<OrderResponse.Item> items = o.getItems().stream()
                .map(i -> new OrderResponse.Item(i.getId(), i.getProductId(), i.getVariantId(), i.getProductName(),
                        i.getSku(), i.getImageUrl(), stringMap(i.getOptionValuesJson()), i.getUnitPrice(), i.getQuantity(),
                        i.getLineTotal()))
                .toList();
        return new OrderResponse(o.getId(), o.getAppId(), o.getOrderNumber(), o.getStatus(), o.getMemberId(),
                new OrderResponse.Customer(o.getCustomerName(), o.getCustomerEmail(), o.getCustomerPhone()),
                new OrderResponse.Address(o.getShipLine1(), o.getShipLine2(), o.getShipCity(), o.getShipState(),
                        o.getShipPostalCode(), o.getShipCountry()),
                items,
                o.getHistory().stream().map(h -> new OrderResponse.HistoryEntry(h.getStatus(), h.getChangedAt(),
                        h.getNote())).toList(),
                o.getCurrency(), o.getSubtotal(), o.getDiscount(), o.getTax(), o.getShipping(), o.getTotal(),
                o.getCouponCode(), o.getPaymentMethod(), o.getPaymentReference(), o.getPaidAt(), o.getCreatedAt(),
                o.getUpdatedAt());
    }
}
