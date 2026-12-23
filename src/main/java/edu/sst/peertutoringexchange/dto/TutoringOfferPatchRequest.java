package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;

/**
 * A field that is omitted from the JSON stays null and is left unchanged. An explicit JSON null
 * arrives as an empty Optional, which fails the constraint inside it. This is a class and not a record
 * because Jackson passes an empty Optional to a record constructor in both cases, while it calls a
 * setter only for fields that are present.
 */
public class TutoringOfferPatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> title;
    private Optional<@NotBlank @Size(min = 5, max = 1000) String> description;
    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> topicTags;
    private Optional<@NotNull @Positive Long> ownerId;

    public Optional<String> getTitle() {
        return title;
    }

    public void setTitle(Optional<String> title) {
        this.title = title.map(Normalizer::text);
    }

    public Optional<String> getDescription() {
        return description;
    }

    public void setDescription(Optional<String> description) {
        this.description = description.map(Normalizer::text);
    }

    public Optional<List<String>> getTopicTags() {
        return topicTags;
    }

    public void setTopicTags(Optional<List<String>> topicTags) {
        this.topicTags = topicTags.map(Normalizer::tags);
    }

    public Optional<Long> getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Optional<Long> ownerId) {
        this.ownerId = ownerId;
    }
}
