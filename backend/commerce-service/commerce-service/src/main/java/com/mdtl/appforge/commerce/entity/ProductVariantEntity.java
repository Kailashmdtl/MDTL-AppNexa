package com.mdtl.appforge.commerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "commerce_product_variants")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private ProductEntity product;

    @Column(length = 100)
    private String sku;

    /** JSON object, e.g. {"Size":"M"}. */
    @Column(name = "option_values", columnDefinition = "NVARCHAR(MAX)")
    private String optionValuesJson;

    /** Null means the product price. */
    @Column(precision = 19, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    /** Optimistic lock: concurrent checkouts cannot oversell a variant. */
    @Version
    @Column(name = "row_version", nullable = false)
    private Long version;
}
