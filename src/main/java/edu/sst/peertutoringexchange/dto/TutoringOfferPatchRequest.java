package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Every field is optional. A field that is omitted or null is left unchanged. */
public record TutoringOfferPatchRequest(
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 2000) String description,
        List<@NotBlank @Size(max = 50) String> topicTags,
        Long ownerId) {

    /** Unlike @NotBlank, @Pattern accepts null, which here means "not supplied". */
    private static final String NOT_BLANK = "(?s).*\\S.*";
}
