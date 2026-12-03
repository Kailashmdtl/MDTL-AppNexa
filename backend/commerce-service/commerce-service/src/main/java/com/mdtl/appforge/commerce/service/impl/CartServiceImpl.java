package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.constants.CommerceEnums.CartStatus;
import com.mdtl.appforge.commerce.constants.CommerceEnums.OrderStatus;
import com.mdtl.appforge.commerce.constants.CommerceEnums.ProductStatus;
import com.mdtl.appforge.commerce.dto.request.AddCartItemRequest;
import com.mdtl.appforge.commerce.dto.request.ApplyCouponRequest;
import com.mdtl.appforge.commerce.dto.request.CheckoutRequest;
import com.mdtl.appforge.commerce.dto.request.UpdateCartItemRequest;
import com.mdtl.appforge.commerce.dto.response.CartCreatedResponse;
import com.mdtl.appforge.commerce.dto.response.CartResponse;
import com.mdtl.appforge.commerce.dto.response.CheckoutResponse;
import com.mdtl.appforge.commerce.entity.*;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.InsufficientStockException;
import com.mdtl.appforge.commerce.exception.PublicAccessException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.*;
import com.mdtl.appforge.commerce.security.CartTokens;
import com.mdtl.appforge.commerce.security.MemberTokenVerifier;
import com.mdtl.appforge.commerce.service.*;
import com.mdtl.appforge.commerce.service.payment.PaymentProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl implements CartService {

    private final CartRepository carts;
    private final ProductRepository products;
    private final CouponRepository coupons;
    private final OrderRepository orders;
    private final StoreSettingsService stores;
    private final MemberTokenVerifier memberTokens;
    private final Map<String, PaymentProvider> payments;
    private final ApplicationEventPublisher events;
    private final CommerceMapper mapper;

    public CartServiceImpl(CartRepository carts, ProductRepository products, CouponRepository coupons,
                           OrderRepository orders, StoreSettingsService stores, MemberTokenVerifier memberTokens,
                           List<PaymentProvider> payments, ApplicationEventPublisher events, CommerceMapper mapper) {
        this.carts = carts;
        this.products = products;
        this.coupons = coupons;
        this.orders = orders;
        this.stores = stores;
        this.memberTokens = memberTokens;
        this.payments = payments.stream().collect(Collectors.toMap(PaymentProvider::method, Function.identity()));
        this.events = events;
        this.mapper = mapper;
    }

    /** A cart line with its live product data. priceable = product ACTIVE and the variant (if any) exists. */
    private record PricedLine(CartItemEntity item, ProductEntity product, ProductVariantEntity variant,
                              BigDecimal unitPrice, boolean priceable, boolean inStock) {
    }

    private record PricedCart(List<PricedLine> lines, PricingCalculator.Totals totals, CouponEntity coupon,
                              String couponMessage) {
    }

    @Override
    @Transactional
    public CartCreatedResponse create(Long appId) {
        StoreSettingsEntity store = store(appId);
        String token = CartTokens.newToken();
        CartEntity cart = new CartEntity();
        cart.setTenantId(store.getTenantId());
        cart.setAppId(appId);
        cart.setTokenHash(CartTokens.hash(token));
        cart.setStatus(CartStatus.OPEN.name());
        cart.setCreatedAt(Instant.now());
        cart = carts.saveAndFlush(cart);
        return new CartCreatedResponse(cart.getId(), token);
    }

    @Override
    @Transactional(readOnly = true)
    public CartResponse get(Long appId, Long cartId, String token) {
        CartEntity cart = cart(appId, cartId, token);
        return view(cart, store(appId));
    }

    @Override
    @Transactional
    public CartResponse addItem(Long appId, Long cartId, String token, AddCartItemRequest request) {
        StoreSettingsEntity store = store(appId);
        CartEntity cart = openCart(appId, cartId, token);
        ProductEntity product = products.findByIdAndAppId(request.productId(), appId)
                .filter(p -> ProductStatus.ACTIVE.name().equals(p.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.productId()));
        ProductVariantEntity variant = resolveVariant(product, request.variantId());
        CartItemEntity line = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(product.getId())
                        && Objects.equals(i.getVariantId(), request.variantId()))
                .findFirst().orElse(null);
        int quantity = request.quantity() + (line == null ? 0 : line.getQuantity());
        if (quantity > 999) {
            throw new BusinessRuleException("At most 999 of one item per cart");
        }
        requireStock(product, variant, quantity);
        if (line == null) {
            line = new CartItemEntity();
            line.setCart(cart);
            line.setProductId(product.getId());
            line.setVariantId(variant == null ? null : variant.getId());
            cart.getItems().add(line);
        }
        line.setQuantity(quantity);
        cart.setUpdatedAt(Instant.now());
        return view(carts.saveAndFlush(cart), store);
    }

    @Override
    @Transactional
    public CartResponse updateItem(Long appId, Long cartId, String token, Long itemId,
                                   UpdateCartItemRequest request) {
        StoreSettingsEntity store = store(appId);
        CartEntity cart = openCart(appId, cartId, token);
        CartItemEntity line = cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", itemId));
        if (request.quantity() == 0) {
            cart.getItems().remove(line);
        } else {
            ProductEntity product = products.findByIdAndAppId(line.getProductId(), appId).orElse(null);
            if (product != null) {
                requireStock(product, variantOf(product, line.getVariantId()), request.quantity());
            }
            line.setQuantity(request.quantity());
        }
        cart.setUpdatedAt(Instant.now());
        return view(carts.saveAndFlush(cart), store);
    }

    @Override
    @Transactional
    public CartResponse applyCoupon(Long appId, Long cartId, String token, ApplyCouponRequest request) {
        StoreSettingsEntity store = store(appId);
        CartEntity cart = openCart(appId, cartId, token);
        String code = CouponServiceImpl.normalize(request.code());
        if (code == null || code.isEmpty()) {
            cart.setCouponCode(null);
        } else {
            CouponEntity coupon = coupons.findByAppIdAndCode(appId, code).orElse(null);
            BigDecimal subtotal = price(cart, store).totals().subtotal();
            String reason = CouponRules.rejectReason(coupon, subtotal, Instant.now());
            if (reason != null) {
                throw new BusinessRuleException(reason);
            }
            cart.setCouponCode(code);
        }
        cart.setUpdatedAt(Instant.now());
        return view(carts.saveAndFlush(cart), store);
    }

    @Override
    @Transactional
    public CheckoutResponse checkout(Long appId, String token, String memberToken, CheckoutRequest request) {
        StoreSettingsEntity store = store(appId);
        Long memberId = memberToken == null ? null : memberTokens.verify(memberToken, appId).memberId();
        PaymentProvider provider = payments.get(request.paymentMethod());
        if (provider == null) {
            throw new BusinessRuleException("Unsupported payment method: " + request.paymentMethod());
        }
        CartEntity cart = openCart(appId, request.cartId(), token);
        if (cart.getItems().isEmpty()) {
            throw new BusinessRuleException("Cart is empty");
        }
        PricedCart priced = price(cart, store);
        for (PricedLine l : priced.lines()) {
            if (!l.priceable()) {
                throw new BusinessRuleException("A product in the cart is no longer available");
            }
        }
        if (cart.getCouponCode() != null) {
            if (priced.coupon() == null) {
                throw new BusinessRuleException("Coupon " + cart.getCouponCode() + " cannot be used: "
                        + priced.couponMessage());
            }
            priced.coupon().setUsedCount(priced.coupon().getUsedCount() + 1);
        }

        // Reserve stock. Each product/variant row is version-checked on flush, so a concurrent checkout that
        // read the same stock fails with an optimistic-lock conflict (409) instead of overselling.
        for (PricedLine l : priced.lines()) {
            ProductEntity p = l.product();
            if (!p.isTrackInventory()) {
                continue;
            }
            int qty = l.item().getQuantity();
            if (l.variant() != null) {
                if (l.variant().getStock() < qty) {
                    throw shortage(p, l.variant().getStock());
                }
                l.variant().setStock(l.variant().getStock() - qty);
            } else {
                if (p.getStock() < qty) {
                    throw shortage(p, p.getStock());
                }
                p.setStock(p.getStock() - qty);
            }
            p.setUpdatedAt(Instant.now());
        }

        Instant now = Instant.now();
        OrderEntity order = new OrderEntity();
        order.setTenantId(store.getTenantId());
        order.setAppId(appId);
        order.setOrderNumber("TMP-" + UUID.randomUUID().toString().replace("-", ""));
        order.moveTo(OrderStatus.PENDING.name(), "Order placed");
        order.setMemberId(memberId);
        order.setCartId(cart.getId());
        order.setCustomerName(request.customer().name().trim());
        order.setCustomerEmail(request.customer().email().trim());
        order.setCustomerPhone(request.customer().phone());
        CheckoutRequest.Address a = request.shippingAddress();
        order.setShipLine1(a.line1());
        order.setShipLine2(a.line2());
        order.setShipCity(a.city());
        order.setShipState(a.state());
        order.setShipPostalCode(a.postalCode());
        order.setShipCountry(a.country());
        order.setCurrency(store.getCurrency());
        PricingCalculator.Totals t = priced.totals();
        order.setSubtotal(t.subtotal());
        order.setDiscount(t.discount());
        order.setTax(t.tax());
        order.setShipping(t.shipping());
        order.setTotal(t.total());
        order.setCouponCode(priced.coupon() == null ? null : priced.coupon().getCode());
        order.setPaymentMethod(provider.method());
        order.setCreatedAt(now);
        for (PricedLine l : priced.lines()) {
            OrderItemEntity oi = new OrderItemEntity();
            oi.setOrder(order);
            oi.setProductId(l.product().getId());
            oi.setVariantId(l.variant() == null ? null : l.variant().getId());
            oi.setProductName(l.product().getName());
            oi.setSku(l.variant() != null && l.variant().getSku() != null ? l.variant().getSku() : l.product().getSku());
            oi.setOptionValuesJson(l.variant() == null ? null : l.variant().getOptionValuesJson());
            List<String> imgs = mapper.strings(l.product().getImagesJson());
            oi.setImageUrl(imgs.isEmpty() ? null : imgs.get(0));
            oi.setUnitPrice(l.unitPrice());
            oi.setQuantity(l.item().getQuantity());
            oi.setLineTotal(PricingCalculator.lineTotal(l.unitPrice(), l.item().getQuantity()));
            order.getItems().add(oi);
        }
        cart.setStatus(CartStatus.CHECKED_OUT.name());
        cart.setUpdatedAt(now);

        // Flush stock, coupon and cart updates now so version conflicts surface inside this transaction.
        products.flush();
        order = orders.saveAndFlush(order);
        order.setOrderNumber(String.format("ORD-%06d", order.getId()));

        PaymentProvider.PaymentResult result = provider.charge(order.getOrderNumber(), order.getTotal(),
                order.getCurrency());
        if (result.success()) {
            order.moveTo(OrderStatus.PAID.name(), "Paid via " + provider.method() + " (" + result.reference() + ")");
            order.setPaidAt(Instant.now());
            order.setPaymentReference(result.reference());
            events.publishEvent(new OrderPaidEvent(order.getTenantId(), appId, order.getId(),
                    order.getOrderNumber(), order.getTotal(), order.getCurrency(), order.getCustomerEmail()));
        }
        order = orders.saveAndFlush(order);
        return new CheckoutResponse(order.getId(), order.getOrderNumber(), order.getStatus(), order.getTotal(),
                order.getCurrency(), order.getPaymentReference());
    }

    // ---- helpers ----

    private static InsufficientStockException shortage(ProductEntity p, int available) {
        return new InsufficientStockException("Insufficient stock for '" + p.getName() + "': " + Math.max(available, 0)
                + " available");
    }

    private StoreSettingsEntity store(Long appId) {
        return stores.publicStore(appId).orElseThrow(() -> new ResourceNotFoundException("Store", appId));
    }

    private CartEntity cart(Long appId, Long cartId, String token) {
        CartEntity cart = carts.findByIdAndAppId(cartId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", cartId));
        if (!CartTokens.matches(token, cart.getTokenHash())) {
            throw PublicAccessException.unauthorized("Invalid cart token");
        }
        return cart;
    }

    private CartEntity openCart(Long appId, Long cartId, String token) {
        CartEntity cart = cart(appId, cartId, token);
        if (!CartStatus.OPEN.name().equals(cart.getStatus())) {
            throw new BusinessRuleException("Cart is already checked out");
        }
        return cart;
    }

    private static ProductVariantEntity variantOf(ProductEntity product, Long variantId) {
        if (variantId == null) {
            return null;
        }
        return product.getVariants().stream().filter(v -> v.getId().equals(variantId)).findFirst().orElse(null);
    }

    private static ProductVariantEntity resolveVariant(ProductEntity product, Long variantId) {
        if (product.getVariants().isEmpty()) {
            if (variantId != null) {
                throw new BusinessRuleException("Product has no variants");
            }
            return null;
        }
        if (variantId == null) {
            throw new BusinessRuleException("Choose a variant of '" + product.getName() + "'");
        }
        ProductVariantEntity v = variantOf(product, variantId);
        if (v == null) {
            throw new ResourceNotFoundException("Variant", variantId);
        }
        return v;
    }

    private static void requireStock(ProductEntity product, ProductVariantEntity variant, int quantity) {
        if (!product.isTrackInventory()) {
            return;
        }
        int available = variant != null ? variant.getStock() : product.getStock();
        if (available < quantity) {
            throw shortage(product, available);
        }
    }

    private PricedCart price(CartEntity cart, StoreSettingsEntity store) {
        Set<Long> ids = cart.getItems().stream().map(CartItemEntity::getProductId).collect(Collectors.toSet());
        Map<Long, ProductEntity> byId = new HashMap<>();
        products.findAllById(ids).stream().filter(p -> p.getAppId().equals(cart.getAppId()))
                .forEach(p -> byId.put(p.getId(), p));
        List<PricedLine> lines = new ArrayList<>();
        List<PricingCalculator.Line> priceable = new ArrayList<>();
        for (CartItemEntity item : cart.getItems()) {
            ProductEntity p = byId.get(item.getProductId());
            ProductVariantEntity v = p == null ? null : variantOf(p, item.getVariantId());
            boolean ok = p != null && ProductStatus.ACTIVE.name().equals(p.getStatus())
                    && (item.getVariantId() == null ? p.getVariants().isEmpty() : v != null);
            BigDecimal unit = !ok ? BigDecimal.ZERO
                    : PricingCalculator.money(v != null && v.getPrice() != null ? v.getPrice() : p.getPrice());
            boolean inStock = ok && (!p.isTrackInventory()
                    || (v != null ? v.getStock() : p.getStock()) >= item.getQuantity());
            lines.add(new PricedLine(item, p, v, unit, ok, inStock));
            if (ok) {
                priceable.add(new PricingCalculator.Line(unit, item.getQuantity()));
            }
        }
        PricingCalculator.Rules rules = new PricingCalculator.Rules(store.getTaxPercent(), store.getShippingFee(),
                store.getFreeShippingOver());
        BigDecimal subtotal = PricingCalculator.subtotal(priceable);
        CouponEntity coupon = null;
        String couponMessage = null;
        if (cart.getCouponCode() != null) {
            CouponEntity c = coupons.findByAppIdAndCode(cart.getAppId(), cart.getCouponCode()).orElse(null);
            couponMessage = CouponRules.rejectReason(c, subtotal, Instant.now());
            if (couponMessage == null) {
                coupon = c;
            }
        }
        PricingCalculator.Totals totals = PricingCalculator.calculate(priceable,
                coupon == null ? null : CouponRules.toDiscount(coupon), rules);
        return new PricedCart(lines, totals, coupon, couponMessage);
    }

    private CartResponse view(CartEntity cart, StoreSettingsEntity store) {
        PricedCart priced = price(cart, store);
        List<CartResponse.Line> lines = priced.lines().stream().map(l -> {
            ProductEntity p = l.product();
            List<String> images = p == null ? List.of() : mapper.strings(p.getImagesJson());
            String sku = l.variant() != null && l.variant().getSku() != null ? l.variant().getSku()
                    : p == null ? null : p.getSku();
            return new CartResponse.Line(l.item().getId(), l.item().getProductId(), l.item().getVariantId(),
                    p == null ? "Unavailable product" : p.getName(), p == null ? null : p.getSlug(), sku,
                    images.isEmpty() ? null : images.get(0),
                    l.variant() == null ? Map.of() : mapper.stringMap(l.variant().getOptionValuesJson()),
                    l.unitPrice(), l.item().getQuantity(),
                    l.priceable() ? PricingCalculator.lineTotal(l.unitPrice(), l.item().getQuantity())
                            : PricingCalculator.money(BigDecimal.ZERO),
                    l.priceable() && l.inStock());
        }).toList();
        int count = cart.getItems().stream().mapToInt(CartItemEntity::getQuantity).sum();
        PricingCalculator.Totals t = priced.totals();
        return new CartResponse(cart.getId(), cart.getStatus(), store.getCurrency(), lines, count,
                cart.getCouponCode(), priced.couponMessage(), t.subtotal(), t.discount(), t.tax(), t.shipping(),
                t.total());
    }
}
