package com.mdtl.appforge.commerce.dto.response;

/** The token is returned only once; send it as X-Cart-Token on every cart call and on checkout. */
public record CartCreatedResponse(Long cartId, String token) {
}
