package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TutoringOfferReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> topicTags,
        @NotNull @Positive Long ownerId) {

    public TutoringOfferReplaceRequest {
        title = Normalizer.text(title);
        description = Normalizer.text(description);
        topicTags = Normalizer.tags(topicTags);
    }
}
