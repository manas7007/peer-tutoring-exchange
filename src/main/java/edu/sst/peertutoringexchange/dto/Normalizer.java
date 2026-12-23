package edu.sst.peertutoringexchange.dto;

import java.util.List;
import java.util.Locale;

/** Applied when a request DTO is constructed, so validation always sees trimmed values. */
final class Normalizer {

    private Normalizer() {
    }

    static String text(String value) {
        return value == null ? null : value.strip();
    }

    static String email(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    static List<String> tags(List<String> values) {
        return values == null ? null : values.stream().map(Normalizer::text).toList();
    }
}
