package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** V1 migration on H2 (MSSQL mode): unique keys, join table, cascades, versions. */
@SpringBootTest
@Transactional
class CommerceRepositoryTest {

    @Autowired
    private ProductRepository products;
    @Autowired
    private CouponRepository coupons;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private CategoryRepository categories;

    private static ProductEntity product(long appId, String slug) {
        ProductEntity p = new ProductEntity();
        p.setTenantId("t");
        p.setAppId(appId);
        p.setName(slug);
        p.setSlug(slug);
        p.setPrice(new BigDecimal("12.34"));
        p.setCurrency("INR");
        p.setStatus("ACTIVE");
        p.setCreatedAt(Instant.now());
        return p;
    }

    @Test
    void productSlugIsUniquePerAppAndCategoriesAndVariantsPersist() {
        CategoryEntity c = new CategoryEntity();
        c.setTenantId("t");
        c.setAppId(71L);
        c.setName("Tees");
        c.setSlug("tees");
        c.setCreatedAt(Instant.now());
        Long categoryId = categories.saveAndFlush(c).getId();

        ProductEntity p = product(71L, "tee");
        p.getCategoryIds().add(categoryId);
        ProductVariantEntity v = new ProductVariantEntity();
        v.setProduct(p);
        v.setOptionValuesJson("{\"Size\":\"M\"}");
        v.setStock(4);
        p.getVariants().add(v);
        p = products.saveAndFlush(p);
        products.saveAndFlush(product(72L, "tee"));

        assertThat(p.getVersion()).isZero();
        assertThat(products.findByAppIdAndSlugAndStatus(71L, "tee", "ACTIVE")).get()
                .satisfies(x -> {
                    assertThat(x.getCategoryIds()).containsExactly(categoryId);
                    assertThat(x.getVariants()).hasSize(1);
                    assertThat(x.getPrice()).isEqualByComparingTo("12.34");
                });
        assertThatThrownBy(() -> products.saveAndFlush(product(71L, "tee")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void couponCodeIsUniquePerApp() {
        coupons.saveAndFlush(coupon(81L, "SAVE"));
        coupons.saveAndFlush(coupon(82L, "SAVE"));
        assertThat(coupons.findByAppIdAndCode(81L, "SAVE")).isPresent();
        assertThatThrownBy(() -> coupons.saveAndFlush(coupon(81L, "SAVE")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void orderNumberIsUniquePerAppAndMemberQueryWorks() {
        orders.saveAndFlush(order(91L, "ORD-000001", 7L));
        orders.saveAndFlush(order(92L, "ORD-000001", null));
        assertThat(orders.findByAppIdAndMemberId(91L, 7L, PageRequest.of(0, 5)).getTotalElements()).isEqualTo(1);
        assertThat(orders.findByAppIdAndOrderNumber(92L, "ORD-000001")).isPresent();
        assertThatThrownBy(() -> orders.saveAndFlush(order(91L, "ORD-000001", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static CouponEntity coupon(long appId, String code) {
        CouponEntity c = new CouponEntity();
        c.setTenantId("t");
        c.setAppId(appId);
        c.setCode(code);
        c.setType("FIXED");
        c.setValue(new BigDecimal("5.00"));
        c.setActive(true);
        c.setCreatedAt(Instant.now());
        return c;
    }

    private static OrderEntity order(long appId, String number, Long memberId) {
        OrderEntity o = new OrderEntity();
        o.setTenantId("t");
        o.setAppId(appId);
        o.setOrderNumber(number);
        o.setStatus("PENDING");
        o.setMemberId(memberId);
        o.setCustomerName("A");
        o.setCustomerEmail("a@b.c");
        o.setShipLine1("l");
        o.setShipCity("c");
        o.setShipPostalCode("p");
        o.setShipCountry("IN");
        o.setCurrency("INR");
        BigDecimal zero = new BigDecimal("0.00");
        o.setSubtotal(zero);
        o.setDiscount(zero);
        o.setTax(zero);
        o.setShipping(zero);
        o.setTotal(zero);
        o.setPaymentMethod("TEST");
        o.setCreatedAt(Instant.now());
        OrderItemEntity i = new OrderItemEntity();
        i.setOrder(o);
        i.setProductId(1L);
        i.setProductName("x");
        i.setUnitPrice(zero);
        i.setQuantity(1);
        i.setLineTotal(zero);
        o.getItems().add(i);
        return o;
    }
}
