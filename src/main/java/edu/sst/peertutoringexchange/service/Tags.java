package edu.sst.peertutoringexchange.service;

import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Tag rules shared by both services. */
final class Tags {

    private Tags() {
    }

    /** Trims each tag and drops repeats that differ only by case, keeping the first spelling. */
    static Collection<String> clean(List<String> tags) {
        TreeSet<String> cleaned = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        tags.forEach(tag -> cleaned.add(tag.strip()));
        return cleaned;
    }

    /** Sorted copy for responses, because a database set has no fixed order. */
    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.strip();
    }
}
