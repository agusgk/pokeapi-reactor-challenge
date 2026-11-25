package com.betwarrior.trainer.infrastructure.web;

import java.util.Locale;

final class Slugs {

    private Slugs() {
    }

    static String normalize(String slug) {
        return slug == null ? null : slug.toLowerCase(Locale.ROOT);
    }
}
