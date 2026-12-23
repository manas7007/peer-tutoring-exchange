package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TutorProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String bio,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> subjectTags) {

    public TutorProfileReplaceRequest {
        name = Normalizer.text(name);
        email = Normalizer.email(email);
        bio = Normalizer.text(bio);
        subjectTags = Normalizer.tags(subjectTags);
    }
}
