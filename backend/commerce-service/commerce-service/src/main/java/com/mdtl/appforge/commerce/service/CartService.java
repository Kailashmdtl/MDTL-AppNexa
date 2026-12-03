package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.AddCartItemRequest;
import com.mdtl.appforge.commerce.dto.request.ApplyCouponRequest;
import com.mdtl.appforge.commerce.dto.request.CheckoutRequest;
import com.mdtl.appforge.commerce.dto.request.UpdateCartItemRequest;
import com.mdtl.appforge.commerce.dto.response.CartCreatedResponse;
import com.mdtl.appforge.commerce.dto.response.CartResponse;
import com.mdtl.appforge.commerce.dto.response.CheckoutResponse;

/** Public carts. Every call except create needs the cart token (X-Cart-Token). */
public interface CartService {

    CartCreatedResponse create(Long appId);

    CartResponse get(Long appId, Long cartId, String token);

    CartResponse addItem(Long appId, Long cartId, String token, AddCartItemRequest request);

    CartResponse updateItem(Long appId, Long cartId, String token, Long itemId, UpdateCartItemRequest request);

    CartResponse applyCoupon(Long appId, Long cartId, String token, ApplyCouponRequest request);

    /**
     * One transaction: re-prices the cart, reserves stock (409 when short, optimistic locking against concurrent
     * checkouts), uses the coupon, creates the order and runs the payment provider.
     *
     * @param memberToken optional site-member token; when present it must be valid and links the order to the member
     */
    CheckoutResponse checkout(Long appId, String token, String memberToken, CheckoutRequest request);
}
