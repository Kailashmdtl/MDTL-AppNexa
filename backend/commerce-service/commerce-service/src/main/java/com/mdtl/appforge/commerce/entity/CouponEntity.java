package com.mdtl.appforge.commerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "commerce_coupons")
@Getter
@Setter
@NoArgsConstructor
public class CouponEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "app_id", nullable = false, updatable = false)
    private Long appId;

    /** Stored upper case. */
    @Column(nullable = false, length = 50)
    private String code;

    /** PERCENT | FIXED. */
    @Column(name = "coupon_type", nullable = false, length = 10)
    private String type;

    @Column(name = "coupon_value", nullable = false, precision = 19, scale = 2)
    private BigDecimal value;

    @Column(name = "min_order", precision = 19, scale = 2)
    private BigDecimal minOrder;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_by", length = 64)
    private String updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    /** Optimistic lock: two checkouts cannot both take the last use of a limited coupon. */
    @Version
    @Column(name = "row_version", nullable = false)
    private Long version;
}
