package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;

/**
 * A field that is omitted from the JSON stays null and is left unchanged. An explicit JSON null
 * arrives as an empty Optional, which fails the constraint inside it. This is a class and not a record
 * because Jackson passes an empty Optional to a record constructor in both cases, while it calls a
 * setter only for fields that are present.
 */
public class TutorProfilePatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> name;
    private Optional<@NotBlank @Email @Size(max = 254) String> email;
    private Optional<@NotBlank @Size(min = 5, max = 1000) String> bio;
    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> subjectTags;

    public Optional<String> getName() {
        return name;
    }

    public void setName(Optional<String> name) {
        this.name = name.map(Normalizer::text);
    }

    public Optional<String> getEmail() {
        return email;
    }

    public void setEmail(Optional<String> email) {
        this.email = email.map(Normalizer::email);
    }

    public Optional<String> getBio() {
        return bio;
    }

    public void setBio(Optional<String> bio) {
        this.bio = bio.map(Normalizer::text);
    }

    public Optional<List<String>> getSubjectTags() {
        return subjectTags;
    }

    public void setSubjectTags(Optional<List<String>> subjectTags) {
        this.subjectTags = subjectTags.map(Normalizer::tags);
    }
}
