package com.mdtl.appforge.commerce.dto.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.Map;

/**
 * Checkout of a cart. Unknown properties are collected in {@code unknown} and rejected with 400, so card numbers or
 * other payment details can never be sent to this service.
 */
public record CheckoutRequest(
        @NotNull Long cartId,
        @NotNull @Valid Customer customer,
        @NotNull @Valid Address shippingAddress,
        @NotBlank @Pattern(regexp = "^TEST$", message = "only TEST is supported") String paymentMethod,
        @JsonAnySetter @Size(max = 0, message = "unknown property; payment card data is never accepted")
        Map<String, Object> unknown) {

    public CheckoutRequest(Long cartId, Customer customer, Address shippingAddress, String paymentMethod) {
        this(cartId, customer, shippingAddress, paymentMethod, null);
    }

    public record Customer(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 40) @Pattern(regexp = "^[0-9+()\\- ]*$", message = "digits, spaces, + - ( )") String phone,
            @JsonAnySetter @Size(max = 0, message = "unknown property; payment card data is never accepted")
            Map<String, Object> unknown) {

        public Customer(String name, String email, String phone) {
            this(name, email, phone, null);
        }
    }

    public record Address(
            @NotBlank @Size(max = 200) String line1,
            @Size(max = 200) String line2,
            @NotBlank @Size(max = 100) String city,
            @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Size(max = 100) String country) {
    }
}
