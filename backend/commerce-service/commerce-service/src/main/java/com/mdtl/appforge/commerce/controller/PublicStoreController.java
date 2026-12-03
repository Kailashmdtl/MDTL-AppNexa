package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import com.mdtl.appforge.commerce.dto.request.AddCartItemRequest;
import com.mdtl.appforge.commerce.dto.request.ApplyCouponRequest;
import com.mdtl.appforge.commerce.dto.request.CheckoutRequest;
import com.mdtl.appforge.commerce.dto.request.UpdateCartItemRequest;
import com.mdtl.appforge.commerce.dto.response.*;
import com.mdtl.appforge.commerce.security.MemberTokenVerifier;
import com.mdtl.appforge.commerce.service.CartService;
import com.mdtl.appforge.commerce.service.CategoryService;
import com.mdtl.appforge.commerce.service.OrderService;
import com.mdtl.appforge.commerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Storefront endpoints (no platform auth). Carts need X-Cart-Token; /my/orders needs a site-member token
 * (Authorization: Bearer); checkout accepts an optional member token to link the order to the member.
 */
@RestController
@RequestMapping(ApiPaths.PUBLIC_APPS + "/{appId}")
@Tag(name = "Storefront (public)")
public class PublicStoreController {

    private final ProductService products;
    private final CategoryService categories;
    private final CartService carts;
    private final OrderService orders;

    public PublicStoreController(ProductService products, CategoryService categories, CartService carts,
                                 OrderService orders) {
        this.products = products;
        this.categories = categories;
        this.carts = carts;
        this.orders = orders;
    }

    @GetMapping("/products")
    @Operation(summary = "ACTIVE products; category = slug or id; sort = newest|price_asc|price_desc|name_asc|name_desc")
    public PageResponse<ProductResponse> products(@PathVariable Long appId,
                                                  @RequestParam(required = false) String category,
                                                  @RequestParam(required = false) String search,
                                                  @RequestParam(required = false) String sort,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return products.publicList(appId, category, search, sort, page, size);
    }

    @GetMapping("/products/{slug}")
    public ProductResponse product(@PathVariable Long appId, @PathVariable String slug) {
        return products.publicGet(appId, slug);
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories(@PathVariable Long appId) {
        return categories.publicList(appId);
    }

    @PostMapping("/carts")
    @ResponseStatus(HttpStatus.CREATED)
    public CartCreatedResponse createCart(@PathVariable Long appId) {
        return carts.create(appId);
    }

    @GetMapping("/carts/{cartId}")
    public CartResponse cart(@PathVariable Long appId, @PathVariable Long cartId,
                             @RequestHeader(ApiPaths.CART_TOKEN_HEADER) String token) {
        return carts.get(appId, cartId, token);
    }

    @PostMapping("/carts/{cartId}/items")
    public CartResponse addItem(@PathVariable Long appId, @PathVariable Long cartId,
                                @RequestHeader(ApiPaths.CART_TOKEN_HEADER) String token,
                                @Valid @RequestBody AddCartItemRequest request) {
        return carts.addItem(appId, cartId, token, request);
    }

    @PatchMapping("/carts/{cartId}/items/{itemId}")
    public CartResponse updateItem(@PathVariable Long appId, @PathVariable Long cartId, @PathVariable Long itemId,
                                   @RequestHeader(ApiPaths.CART_TOKEN_HEADER) String token,
                                   @Valid @RequestBody UpdateCartItemRequest request) {
        return carts.updateItem(appId, cartId, token, itemId, request);
    }

    @PostMapping("/carts/{cartId}/coupon")
    public CartResponse applyCoupon(@PathVariable Long appId, @PathVariable Long cartId,
                                    @RequestHeader(ApiPaths.CART_TOKEN_HEADER) String token,
                                    @Valid @RequestBody ApplyCouponRequest request) {
        return carts.applyCoupon(appId, cartId, token, request);
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create the order, reserve stock (409 when short), use the coupon and pay (TEST)")
    public CheckoutResponse checkout(@PathVariable Long appId,
                                     @RequestHeader(ApiPaths.CART_TOKEN_HEADER) String token,
                                     @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                                     String authorization,
                                     @Valid @RequestBody CheckoutRequest request) {
        return carts.checkout(appId, token, MemberTokenVerifier.bearer(authorization), request);
    }

    @GetMapping("/orders/{orderNumber}")
    @Operation(summary = "Order lookup by number; email must match the order")
    public OrderResponse order(@PathVariable Long appId, @PathVariable String orderNumber,
                               @RequestParam String email) {
        return orders.publicLookup(appId, orderNumber, email);
    }

    @GetMapping("/my/orders")
    @Operation(summary = "Orders of the signed-in site member (member token required)")
    public PageResponse<OrderResponse> myOrders(@PathVariable Long appId,
                                                @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                                                String authorization,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return orders.myOrders(appId, MemberTokenVerifier.bearer(authorization), page, size);
    }
}
