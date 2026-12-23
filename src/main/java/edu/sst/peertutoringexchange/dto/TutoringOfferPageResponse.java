package edu.sst.peertutoringexchange.dto;

import java.util.List;

public record TutoringOfferPageResponse(
        List<TutoringOfferResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {
}
