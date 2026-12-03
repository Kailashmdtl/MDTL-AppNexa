package com.mdtl.appforge.booking.service.impl;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** Unguessable booking references: "BK-" + 12 SecureRandom chars from a 32-char alphabet (60 bits). */
@Component
public class ReferenceGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 12;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder sb = new StringBuilder("BK-");
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
