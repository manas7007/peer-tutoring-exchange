package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        profile.setName(Inputs.text("name", request.name()));
        profile.setEmail(availableEmail(request.email(), null));
        profile.setBio(Inputs.text("bio", request.bio()));
        profile.setSubjectTags(Inputs.tags("subjectTags", request.subjectTags()));
        return save(profile);
    }

    public TutorProfilePageResponse findAll(int page, int size) {
        return toPageResponse(profiles.findAll(Inputs.pageable(page, size)), page, size);
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = availableEmail(request.email(), id);
        profile.setName(Inputs.text("name", request.name()));
        profile.setEmail(email);
        profile.setBio(Inputs.text("bio", request.bio()));
        profile.setSubjectTags(Inputs.tags("subjectTags", request.subjectTags()));
        return save(profile);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        // Email first: the lookup query would otherwise flush half-applied changes.
        if (request.getEmail() != null) {
            profile.setEmail(availableEmail(request.getEmail().orElseThrow(), id));
        }
        if (request.getName() != null) {
            profile.setName(Inputs.text("name", request.getName().orElseThrow()));
        }
        if (request.getBio() != null) {
            profile.setBio(Inputs.text("bio", request.getBio().orElseThrow()));
        }
        if (request.getSubjectTags() != null) {
            profile.setSubjectTags(Inputs.tags("subjectTags", request.getSubjectTags().orElseThrow()));
        }
        return save(profile);
    }

    public TutorProfilePageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(
                profiles.findDistinctByTag(Inputs.searchTag(tag), Inputs.pageable(page, size)), page, size);
    }

    private TutorProfile getProfile(Long id) {
        return profiles.findById(id).orElseThrow(() -> new TutorProfileNotFoundException(id));
    }

    /** Returns the email, or fails with 409 if a different profile already uses it. */
    private String availableEmail(String email, Long currentId) {
        Inputs.text("email", email);
        profiles.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateTutorProfileEmailException(email);
                });
        return email;
    }

    /** Flushes now, so that two simultaneous requests for one email still end in 409, not 500. */
    private TutorProfileResponse save(TutorProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateTutorProfileEmailException(profile.getEmail());
        }
    }

    /** With no matches, first and last are both true whichever page was requested. */
    private TutorProfilePageResponse toPageResponse(Page<TutorProfile> found, int page, int size) {
        return new TutorProfilePageResponse(found.map(this::toResponse).getContent(), page, size,
                found.getTotalElements(), found.getTotalPages(),
                page == 0 || found.getTotalElements() == 0, page >= found.getTotalPages() - 1);
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(), profile.getBio(),
                Inputs.sorted(profile.getSubjectTags()));
    }
}
