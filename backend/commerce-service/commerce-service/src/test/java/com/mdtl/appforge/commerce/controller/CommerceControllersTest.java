package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.dto.request.CheckoutRequest;
import com.mdtl.appforge.commerce.dto.request.OrderStatusRequest;
import com.mdtl.appforge.commerce.dto.response.*;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.GlobalExceptionHandler;
import com.mdtl.appforge.commerce.exception.InsufficientStockException;
import com.mdtl.appforge.commerce.exception.PublicAccessException;
import com.mdtl.appforge.commerce.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CommerceControllersTest {

    private static final String CHECKOUT = """
            {"cartId":3,"customer":{"name":"Asha","email":"asha@example.com","phone":"+91 98"},
             "shippingAddress":{"line1":"1 Main","city":"Chennai","postalCode":"600001","country":"IN"},
             "paymentMethod":"TEST"}""";

    private ProductService products;
    private CategoryService categories;
    private CouponService coupons;
    private CartService carts;
    private OrderService orders;
    private StoreSettingsService settings;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        products = mock(ProductService.class);
        categories = mock(CategoryService.class);
        coupons = mock(CouponService.class);
        carts = mock(CartService.class);
        orders = mock(OrderService.class);
        settings = mock(StoreSettingsService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new PublicStoreController(products, categories, carts, orders),
                        new ProductController(products), new CategoryController(categories),
                        new CouponController(coupons), new OrderController(orders), new SettingsController(settings))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private static ProductResponse product() {
        return new ProductResponse(1L, 5L, "Shirt", "shirt", null, List.of(), new BigDecimal("10.00"), null, "INR",
                null, true, 3, true, "ACTIVE", List.of(), List.of(), List.of(), Instant.now(), null, 0L);
    }

    @Test
    void publicProductsPassFilters() throws Exception {
        when(products.publicList(5L, "tees", "blue", "price_asc", 1, 10))
                .thenReturn(new PageResponse<>(List.of(product()), 1, 10, 11, 2));
        mvc.perform(get("/api/v1/public/apps/5/products").param("category", "tees").param("search", "blue")
                        .param("sort", "price_asc").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].slug").value("shirt"))
                .andExpect(jsonPath("$.content[0].price").value(10.00))
                .andExpect(jsonPath("$.totalElements").value(11));
    }

    @Test
    void cartNeedsTokenHeader() throws Exception {
        when(carts.create(5L)).thenReturn(new CartCreatedResponse(3L, "tok"));
        mvc.perform(post("/api/v1/public/apps/5/carts"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cartId").value(3))
                .andExpect(jsonPath("$.token").value("tok"));
        mvc.perform(get("/api/v1/public/apps/5/carts/3")).andExpect(status().isUnauthorized());
        when(carts.get(5L, 3L, "bad")).thenThrow(PublicAccessException.unauthorized("Invalid cart token"));
        mvc.perform(get("/api/v1/public/apps/5/carts/3").header("X-Cart-Token", "bad"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid cart token"));
    }

    @Test
    void addItemValidatesQuantity() throws Exception {
        mvc.perform(post("/api/v1/public/apps/5/carts/3/items").header("X-Cart-Token", "t")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());
        verifyNoInteractions(carts);
    }

    @Test
    void checkoutReturnsOrderAndPassesMemberToken() throws Exception {
        when(carts.checkout(eq(5L), eq("t"), eq("m"), any(CheckoutRequest.class)))
                .thenReturn(new CheckoutResponse(9L, "ORD-000009", "PAID", new BigDecimal("248.00"), "INR", "TEST-1"));
        mvc.perform(post("/api/v1/public/apps/5/checkout").header("X-Cart-Token", "t")
                        .header("Authorization", "Bearer m")
                        .contentType(MediaType.APPLICATION_JSON).content(CHECKOUT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("ORD-000009"))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.total").value(248.00))
                .andExpect(jsonPath("$.paymentReference").value("TEST-1"));
    }

    @Test
    void checkoutRejectsCardData() throws Exception {
        String withCard = CHECKOUT.replace("\"paymentMethod\":\"TEST\"",
                "\"paymentMethod\":\"TEST\",\"cardNumber\":\"4111111111111111\"");
        mvc.perform(post("/api/v1/public/apps/5/checkout").header("X-Cart-Token", "t")
                        .contentType(MediaType.APPLICATION_JSON).content(withCard))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.unknown").exists());
        String cardOnCustomer = CHECKOUT.replace("\"phone\":\"+91 98\"", "\"phone\":\"+91 98\",\"cvv\":\"123\"");
        mvc.perform(post("/api/v1/public/apps/5/checkout").header("X-Cart-Token", "t")
                        .contentType(MediaType.APPLICATION_JSON).content(cardOnCustomer))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/public/apps/5/checkout").header("X-Cart-Token", "t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHECKOUT.replace("\"TEST\"", "\"CARD\"")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(carts);
    }

    @Test
    void checkoutOutOfStockIs409() throws Exception {
        when(carts.checkout(eq(5L), eq("t"), isNull(), any(CheckoutRequest.class)))
                .thenThrow(new InsufficientStockException("Insufficient stock for 'Shirt': 0 available"));
        mvc.perform(post("/api/v1/public/apps/5/checkout").header("X-Cart-Token", "t")
                        .contentType(MediaType.APPLICATION_JSON).content(CHECKOUT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void invalidStatusChangeIs422() throws Exception {
        when(orders.changeStatus(eq("t1"), eq(5L), eq(9L), any(OrderStatusRequest.class)))
                .thenThrow(new BusinessRuleException("Cannot change order status from DELIVERED to PAID"));
        mvc.perform(patch("/api/v1/commerce/apps/5/orders/9/status").header("X-Tenant-Id", "t1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PAID\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(patch("/api/v1/commerce/apps/5/orders/9/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminProductCreateReturns201AndValidates() throws Exception {
        when(products.create(eq("default"), eq(5L), any())).thenReturn(product());
        mvc.perform(post("/api/v1/commerce/apps/5/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Shirt\",\"price\":10.00,\"status\":\"ACTIVE\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/commerce/apps/5/products/1"));
        mvc.perform(post("/api/v1/commerce/apps/5/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Shirt\",\"price\":-1,\"status\":\"LIVE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
    }

    @Test
    void myOrdersAndLookup() throws Exception {
        when(orders.myOrders(5L, null, 0, 20)).thenThrow(PublicAccessException.unauthorized("Member token required"));
        mvc.perform(get("/api/v1/public/apps/5/my/orders")).andExpect(status().isUnauthorized());
        when(orders.publicLookup(5L, "ORD-000009", "a@b.c")).thenReturn(new OrderResponse(9L, 5L, "ORD-000009",
                "PAID", null, new OrderResponse.Customer("A", "a@b.c", null),
                new OrderResponse.Address("l", null, "c", null, "p", "IN"),
                List.of(new OrderResponse.Item(1L, 1L, null, "Shirt", null, null, Map.of(), new BigDecimal("10.00"), 1,
                        new BigDecimal("10.00"))),
                List.of(new OrderResponse.HistoryEntry("PAID", Instant.now(), null)),
                "INR", new BigDecimal("10.00"), new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("0.00"), new BigDecimal("10.00"), null, "TEST", "TEST-1", Instant.now(),
                Instant.now(), null));
        mvc.perform(get("/api/v1/public/apps/5/orders/ORD-000009").param("email", "a@b.c"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].name").value("Shirt"))
                .andExpect(jsonPath("$.customer.email").value("a@b.c"));
    }

    @Test
    void settingsAreValidated() throws Exception {
        mvc.perform(put("/api/v1/commerce/apps/5/settings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"inr\",\"taxPercent\":120,\"shippingFee\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.currency").exists())
                .andExpect(jsonPath("$.fieldErrors.taxPercent").exists());
    }
}
