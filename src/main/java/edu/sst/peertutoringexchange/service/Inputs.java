package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Input rules shared by both services, for values that request validation does not cover. */
final class Inputs {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_TAG_LENGTH = 40;

    private Inputs() {
    }

    /** PostgreSQL cannot store the NUL character, although it is legal in JSON strings and URLs. */
    static String text(String field, String value) {
        if (value.indexOf('\0') >= 0) {
            throw new InvalidRequestException(field + " must not contain the NUL character");
        }
        return value;
    }

    /** Drops tags that repeat an earlier one apart from case, keeping the first spelling. */
    static Collection<String> tags(String field, List<String> tags) {
        TreeSet<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        tags.forEach(tag -> unique.add(text(field, tag)));
        return unique;
    }

    static String searchTag(String tag) {
        if (tag == null || tag.isBlank() || tag.strip().length() > MAX_TAG_LENGTH) {
            throw new InvalidRequestException("tag must have 1 to " + MAX_TAG_LENGTH + " characters");
        }
        return text("tag", tag.strip());
    }

    /**
     * Sorted by ID, so pages stay consistent. The database offset must fit in an int, so a page index
     * beyond that limit is lowered to the last possible one, which is just as empty.
     */
    static Pageable pageable(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException(
                    "page must be 0 or more, and size must be from 1 to " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(Math.min(page, Integer.MAX_VALUE / size), size, Sort.by("id"));
    }

    /** Sorted copy for responses, because a database set has no fixed order. */
    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
