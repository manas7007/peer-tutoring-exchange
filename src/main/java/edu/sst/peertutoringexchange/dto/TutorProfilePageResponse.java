package edu.sst.peertutoringexchange.dto;

import java.util.List;

public record TutorProfilePageResponse(
        List<TutorProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {
}
