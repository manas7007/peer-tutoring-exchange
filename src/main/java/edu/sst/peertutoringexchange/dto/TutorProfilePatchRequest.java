package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Every field is optional. A field that is omitted or null is left unchanged. */
public record TutorProfilePatchRequest(
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 100) String name,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Email @Size(max = 255) String email,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 1000) String bio,
        List<@NotBlank @Size(max = 50) String> subjectTags) {

    /** Unlike @NotBlank, @Pattern accepts null, which here means "not supplied". */
    private static final String NOT_BLANK = "(?s).*\\S.*";
}
