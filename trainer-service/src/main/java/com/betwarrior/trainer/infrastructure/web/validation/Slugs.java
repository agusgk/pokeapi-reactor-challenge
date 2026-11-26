package com.betwarrior.trainer.infrastructure.web.validation;

import java.util.Locale;

public final class Slugs {

    private Slugs() {
    }

    public static String normalize(String slug) {
        return slug == null ? null : slug.toLowerCase(Locale.ROOT);
    }
}
