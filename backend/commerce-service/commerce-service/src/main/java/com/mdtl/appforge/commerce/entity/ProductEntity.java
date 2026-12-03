package com.mdtl.appforge.commerce.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "commerce_products")
@Getter
@Setter
@NoArgsConstructor
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "app_id", nullable = false, updatable = false)
    private Long appId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String slug;

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String description;

    /** JSON array of image URLs. */
    @Column(name = "images", columnDefinition = "NVARCHAR(MAX)")
    private String imagesJson;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "compare_at_price", precision = 19, scale = 2)
    private BigDecimal compareAtPrice;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(length = 100)
    private String sku;

    @Column(name = "track_inventory", nullable = false)
    private boolean trackInventory;

    @Column(nullable = false)
    private int stock;

    /** DRAFT | ACTIVE | ARCHIVED. */
    @Column(nullable = false, length = 20)
    private String status;

    /** JSON array [{name, values[]}]. */
    @Column(name = "options", columnDefinition = "NVARCHAR(MAX)")
    private String optionsJson;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "commerce_product_categories", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "category_id", nullable = false)
    private Set<Long> categoryIds = new LinkedHashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProductVariantEntity> variants = new ArrayList<>();

    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_by", length = 64)
    private String updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    /** Optimistic lock: concurrent checkouts cannot oversell the product. */
    @Version
    @Column(name = "row_version", nullable = false)
    private Long version;
}
