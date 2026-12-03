package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.Size;

/** A blank or null code removes the coupon from the cart. */
public record ApplyCouponRequest(@Size(max = 50) String code) {
}
