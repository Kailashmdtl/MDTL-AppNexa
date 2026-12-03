package com.mdtl.appforge.commerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Store settings of one app. */
@Entity
@Table(name = "commerce_settings")
@Getter
@Setter
@NoArgsConstructor
public class StoreSettingsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "app_id", nullable = false, updatable = false)
    private Long appId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "tax_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxPercent;

    @Column(name = "shipping_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal shippingFee;

    @Column(name = "free_shipping_over", precision = 19, scale = 2)
    private BigDecimal freeShippingOver;

    @Column(name = "updated_by", length = 64)
    private String updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private Long version;
}
