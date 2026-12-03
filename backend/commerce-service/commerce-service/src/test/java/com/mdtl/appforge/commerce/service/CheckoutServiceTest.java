package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.*;
import com.mdtl.appforge.commerce.dto.response.*;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.InsufficientStockException;
import com.mdtl.appforge.commerce.exception.PublicAccessException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.repository.OrderRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** End-to-end store flow on H2 (MSSQL mode), not transactional so commits and row versions are real. */
@SpringBootTest(properties = "appforge.security.jwt-secret=" + CheckoutServiceTest.SECRET)
class CheckoutServiceTest {

    static final String SECRET = "0123456789abcdef0123456789abcdef-checkout";
    private static final String TENANT = "t1";
    private static final AtomicLong APP_IDS = new AtomicLong(9000 + (System.nanoTime() % 1000));

    @Autowired
    private StoreSettingsService settings;
    @Autowired
    private ProductService products;
    @Autowired
    private CouponService coupons;
    @Autowired
    private CartService carts;
    @Autowired
    private OrderService orders;
    @Autowired
    private OrderRepository orderRepository;

    private Long appId;

    @BeforeEach
    void store() {
        appId = APP_IDS.incrementAndGet();
        settings.update(TENANT, appId, new SettingsRequest("INR", new BigDecimal("10"), new BigDecimal("50"),
                new BigDecimal("1000")));
    }

    private ProductResponse product(String name, String price, int stock) {
        return products.create(TENANT, appId, new ProductRequest(name, null, null, List.of("https://img/x.png"),
                new BigDecimal(price), null, null, "SKU-" + name, true, stock, "ACTIVE", null, null, null));
    }

    private CheckoutRequest checkoutOf(Long cartId) {
        return new CheckoutRequest(cartId, new CheckoutRequest.Customer("Asha", "asha@example.com", "+91 99"),
                new CheckoutRequest.Address("1 Main St", null, "Chennai", "TN", "600001", "IN"), "TEST");
    }

    private CartCreatedResponse cartWith(Long productId, Long variantId, int qty) {
        CartCreatedResponse cart = carts.create(appId);
        carts.addItem(appId, cart.cartId(), cart.token(), new AddCartItemRequest(productId, variantId, qty));
        return cart;
    }

    @Test
    void checkoutPricesOnServerReservesStockUsesCouponAndPays() {
        ProductResponse p = product("shirt", "100.00", 5);
        coupons.create(TENANT, appId, new CouponRequest("save10", "PERCENT", new BigDecimal("10"), null, null, null,
                1, true));
        CartCreatedResponse cart = cartWith(p.id(), null, 2);

        CartResponse priced = carts.applyCoupon(appId, cart.cartId(), cart.token(), new ApplyCouponRequest("SAVE10"));
        assertThat(priced.subtotal()).isEqualByComparingTo("200.00");
        assertThat(priced.discount()).isEqualByComparingTo("20.00");
        assertThat(priced.tax()).isEqualByComparingTo("18.00");
        assertThat(priced.shipping()).isEqualByComparingTo("50.00");
        assertThat(priced.total()).isEqualByComparingTo("248.00");
        assertThat(priced.lines().get(0).available()).isTrue();

        CheckoutResponse result = carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId()));
        assertThat(result.status()).isEqualTo("PAID");
        assertThat(result.orderNumber()).matches("ORD-\\d{6,}");
        assertThat(result.total()).isEqualByComparingTo("248.00");
        assertThat(result.paymentReference()).startsWith("TEST-");

        assertThat(products.get(TENANT, appId, p.id()).stock()).isEqualTo(3);
        assertThat(coupons.list(TENANT, appId).get(0).usedCount()).isEqualTo(1);
        OrderResponse order = orders.publicLookup(appId, result.orderNumber(), "ASHA@example.com");
        assertThat(order.lines()).hasSize(1);
        assertThat(order.lines().get(0).lineTotal()).isEqualByComparingTo("200.00");
        assertThat(order.couponCode()).isEqualTo("SAVE10");
        assertThat(order.lines().get(0).image()).isEqualTo("https://img/x.png");
        assertThat(order.history()).extracting(OrderResponse.HistoryEntry::status).containsExactly("PENDING", "PAID");

        // The cart cannot be checked out twice and the used-up coupon is refused on a new cart.
        assertThatThrownBy(() -> carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId())))
                .isInstanceOf(BusinessRuleException.class);
        CartCreatedResponse other = cartWith(p.id(), null, 1);
        assertThatThrownBy(() -> carts.applyCoupon(appId, other.cartId(), other.token(),
                new ApplyCouponRequest("SAVE10"))).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("usage limit");
    }

    @Test
    void insufficientStockFailsWithoutSideEffects() {
        ProductResponse p = product("mug", "10.00", 5);
        CartCreatedResponse cart = cartWith(p.id(), null, 4);
        assertThatThrownBy(() -> carts.addItem(appId, cart.cartId(), cart.token(),
                new AddCartItemRequest(p.id(), null, 2))).isInstanceOf(InsufficientStockException.class);

        // Stock drops after the item was added: checkout must refuse (409) and change nothing.
        products.update(TENANT, appId, p.id(), new ProductRequest("mug", p.slug(), null, null,
                new BigDecimal("10.00"), null, null, null, true, 3, "ACTIVE", null, null, null));
        assertThat(carts.get(appId, cart.cartId(), cart.token()).lines().get(0).available()).isFalse();
        long before = orderRepository.countByAppId(appId);
        assertThatThrownBy(() -> carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId())))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(orderRepository.countByAppId(appId)).isEqualTo(before);
        assertThat(products.get(TENANT, appId, p.id()).stock()).isEqualTo(3);
        assertThat(carts.get(appId, cart.cartId(), cart.token()).status()).isEqualTo("OPEN");
    }

    @Test
    void concurrentCheckoutsCannotOversell() throws Exception {
        ProductResponse p = product("last-one", "99.00", 1);
        int buyers = 6;
        List<CartCreatedResponse> cartsList = new ArrayList<>();
        for (int i = 0; i < buyers; i++) {
            cartsList.add(cartWith(p.id(), null, 1));
        }
        ExecutorService pool = Executors.newFixedThreadPool(buyers);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (CartCreatedResponse c : cartsList) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    carts.checkout(appId, c.token(), null, checkoutOf(c.cartId()));
                    ok.incrementAndGet();
                } catch (InsufficientStockException | OptimisticLockingFailureException e) {
                    conflicts.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(ok.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(buyers - 1);
        assertThat(products.get(TENANT, appId, p.id()).stock()).isZero();
        assertThat(orderRepository.countByAppId(appId)).isEqualTo(1);
    }

    @Test
    void orderStatusMachineAndRestockOnCancel() {
        ProductResponse p = product("lamp", "40.00", 2);
        CartCreatedResponse cart = cartWith(p.id(), null, 2);
        CheckoutResponse r = carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId()));
        assertThat(products.get(TENANT, appId, p.id()).stock()).isZero();

        OrderResponse fulfilled = orders.changeStatus(TENANT, appId, r.orderId(), new OrderStatusRequest("FULFILLED"));
        assertThat(fulfilled.status()).isEqualTo("FULFILLED");
        assertThat(fulfilled.history()).extracting(OrderResponse.HistoryEntry::status)
                .containsExactly("PENDING", "PAID", "FULFILLED");
        assertThatThrownBy(() -> orders.changeStatus(TENANT, appId, r.orderId(), new OrderStatusRequest("CANCELLED")))
                .isInstanceOf(BusinessRuleException.class);

        CartCreatedResponse second = cartWith(product("bulb", "5.00", 3).id(), null, 3);
        CheckoutResponse r2 = carts.checkout(appId, second.token(), null, checkoutOf(second.cartId()));
        OrderResponse cancelled = orders.changeStatus(TENANT, appId, r2.orderId(), new OrderStatusRequest("CANCELLED"));
        assertThat(cancelled.status()).isEqualTo("CANCELLED");
        Long bulbId = cancelled.lines().get(0).productId();
        assertThat(products.get(TENANT, appId, bulbId).stock()).isEqualTo(3);

        PageResponse<OrderResponse> paid = orders.list(TENANT, appId, "FULFILLED", null, null, null, 0, 20);
        assertThat(paid.content()).extracting(OrderResponse::id).containsExactly(r.orderId());
        assertThat(orders.list(TENANT, appId, null, "asha", null, null, 0, 20).totalElements()).isEqualTo(2);
        // Other tenants cannot see the store.
        assertThatThrownBy(() -> orders.get("other", appId, r.orderId())).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cartTokenAndOrderLookupAreChecked() {
        ProductResponse p = product("cap", "15.00", 10);
        CartCreatedResponse cart = cartWith(p.id(), null, 1);
        assertThatThrownBy(() -> carts.get(appId, cart.cartId(), "wrong")).isInstanceOf(PublicAccessException.class);
        CheckoutResponse r = carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId()));
        assertThatThrownBy(() -> orders.publicLookup(appId, r.orderNumber(), "someone@else.com"))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> orders.publicLookup(appId + 1, r.orderNumber(), "asha@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void variantsAreRequiredAndUseTheirOwnPriceAndStock() {
        ProductResponse p = products.create(TENANT, appId, new ProductRequest("tee", null, null, null,
                new BigDecimal("20.00"), null, "INR", null, true, 0, "ACTIVE", null,
                List.of(new ProductRequest.OptionRequest("Size", List.of("S", "M"))),
                List.of(new ProductRequest.VariantRequest(null, "TEE-S", Map.of("Size", "S"), null, 1),
                        new ProductRequest.VariantRequest(null, "TEE-M", Map.of("Size", "M"),
                                new BigDecimal("25.00"), 5))));
        Long small = p.variants().get(0).id();
        Long medium = p.variants().get(1).id();
        CartCreatedResponse cart = carts.create(appId);
        assertThatThrownBy(() -> carts.addItem(appId, cart.cartId(), cart.token(),
                new AddCartItemRequest(p.id(), null, 1))).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> carts.addItem(appId, cart.cartId(), cart.token(),
                new AddCartItemRequest(p.id(), small, 2))).isInstanceOf(InsufficientStockException.class);
        carts.addItem(appId, cart.cartId(), cart.token(), new AddCartItemRequest(p.id(), small, 1));
        CartResponse view = carts.addItem(appId, cart.cartId(), cart.token(), new AddCartItemRequest(p.id(), medium, 2));
        assertThat(view.subtotal()).isEqualByComparingTo("70.00");
        assertThat(view.lines().get(1).optionValues()).containsEntry("Size", "M");

        Long itemId = view.lines().get(1).itemId();
        CartResponse removed = carts.updateItem(appId, cart.cartId(), cart.token(), itemId,
                new UpdateCartItemRequest(0));
        assertThat(removed.lines()).hasSize(1);

        carts.checkout(appId, cart.token(), null, checkoutOf(cart.cartId()));
        assertThat(products.get(TENANT, appId, p.id()).variants().get(0).stock()).isZero();
    }

    @Test
    void memberCheckoutShowsUpInMyOrders() {
        ProductResponse p = product("book", "12.50", 10);
        CartCreatedResponse cart = cartWith(p.id(), null, 1);
        String token = memberToken(appId, 42L);
        CheckoutResponse r = carts.checkout(appId, cart.token(), token, checkoutOf(cart.cartId()));

        PageResponse<OrderResponse> mine = orders.myOrders(appId, token, 0, 10);
        assertThat(mine.content()).extracting(OrderResponse::orderNumber).containsExactly(r.orderNumber());
        assertThat(mine.content().get(0).memberId()).isEqualTo(42L);
        assertThatThrownBy(() -> orders.myOrders(appId, memberToken(appId + 1, 42L), 0, 10))
                .isInstanceOf(PublicAccessException.class);
        assertThatThrownBy(() -> orders.myOrders(appId, null, 0, 10)).isInstanceOf(PublicAccessException.class);
    }

    private static String memberToken(Long appId, Long memberId) {
        JwtEncoder enc = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(String.valueOf(memberId))
                .audience(List.of("site:" + appId)).issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofDays(7))).claim("typ", "member").build();
        return enc.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
