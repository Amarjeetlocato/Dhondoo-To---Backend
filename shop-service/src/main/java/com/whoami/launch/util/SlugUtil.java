package com.whoami.launch.util;

import java.util.UUID;

public final class SlugUtil {

    private SlugUtil() {
    }

    public static String generate(String businessName) {
        if (businessName == null) {
            businessName = "shop";
        }

        String base = businessName
                .toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", "-");

        if (base.isBlank()) {
            base = "shop";
        }

        if (base.length() > 140) {
            base = base.substring(0, 140);
        }

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 6);

        return base + "-" + suffix;
    }
}