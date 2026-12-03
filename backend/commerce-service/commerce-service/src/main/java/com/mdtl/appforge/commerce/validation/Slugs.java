package com.mdtl.appforge.commerce.validation;

import java.text.Normalizer;
import java.util.Locale;

/** Derives URL slugs ("Blue T-Shirt!" to "blue-t-shirt"). */
public final class Slugs {

    private Slugs() {
    }

    public static String of(String preferred, String name, int maxLength) {
        String source = preferred != null && !preferred.isBlank() ? preferred : name;
        String s = Normalizer.normalize(source == null ? "" : source, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (s.length() > maxLength) {
            s = s.substring(0, maxLength).replaceAll("-+$", "");
        }
        return s.isEmpty() ? "item" : s;
    }
}
