package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {

    private final TutorProfileRepository profiles;

    public TutorProfileService(TutorProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        TutorProfile profile = new TutorProfile();
        profile.setName(request.name().strip());
        profile.setEmail(availableEmail(request.email(), null));
        profile.setBio(request.bio().strip());
        profile.setSubjectTags(Tags.clean(request.subjectTags()));
        return save(profile);
    }

    public List<TutorProfileResponse> findAll() {
        return profiles.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = availableEmail(request.email(), id);
        profile.setName(request.name().strip());
        profile.setEmail(email);
        profile.setBio(request.bio().strip());
        profile.setSubjectTags(Tags.clean(request.subjectTags()));
        return save(profile);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        // Email first: the lookup query would otherwise flush half-applied changes.
        if (request.email() != null) {
            profile.setEmail(availableEmail(request.email(), id));
        }
        if (request.name() != null) {
            profile.setName(request.name().strip());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().strip());
        }
        if (request.subjectTags() != null) {
            profile.setSubjectTags(Tags.clean(request.subjectTags()));
        }
        return save(profile);
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(Tags.requireSearchTag(tag)).stream().map(this::toResponse).toList();
    }

    private TutorProfile getProfile(Long id) {
        return profiles.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tutor profile not found with id " + id));
    }

    /** Returns the normalised email, or fails with 409 if a different profile already uses it. */
    private String availableEmail(String email, Long currentId) {
        String normalised = email.strip().toLowerCase(Locale.ROOT);
        profiles.findByEmailIgnoreCase(normalised)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
        return normalised;
    }

    /** Flushes now, so that two simultaneous requests for one email still end in 409, not 500. */
    private TutorProfileResponse save(TutorProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Email is already used by another tutor profile");
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(), profile.getBio(),
                Tags.sorted(profile.getSubjectTags()));
    }
}
