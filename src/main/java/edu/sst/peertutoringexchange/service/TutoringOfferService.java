package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TutoringOfferService {

    private final TutoringOfferRepository offers;
    private final TutorProfileRepository profiles;

    public TutoringOfferService(TutoringOfferRepository offers, TutorProfileRepository profiles) {
        this.offers = offers;
        this.profiles = profiles;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutoringOffer offer = new TutoringOffer();
        offer.setOwner(getOwner(request.ownerId()));
        offer.setTitle(request.title().strip());
        offer.setDescription(request.description().strip());
        offer.setTopicTags(Tags.clean(request.topicTags()));
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> findAll() {
        return toResponses(offers.findAll(Sort.by("id")));
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        offer.setOwner(getOwner(request.ownerId()));
        offer.setTitle(request.title().strip());
        offer.setDescription(request.description().strip());
        offer.setTopicTags(Tags.clean(request.topicTags()));
        return toResponse(offers.save(offer));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.ownerId() != null) {
            offer.setOwner(getOwner(request.ownerId()));
        }
        if (request.title() != null) {
            offer.setTitle(request.title().strip());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().strip());
        }
        if (request.topicTags() != null) {
            offer.setTopicTags(Tags.clean(request.topicTags()));
        }
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return toResponses(offers.findDistinctByTag(Tags.requireSearchTag(tag)));
    }

    /** An unknown owner is a 404; a known owner without offers gives an empty list. */
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return toResponses(offers.findByOwner_Id(ownerId, Sort.by("id")));
    }

    private TutoringOffer getOffer(Long id) {
        return offers.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tutoring offer not found with id " + id));
    }

    private TutorProfile getOwner(Long ownerId) {
        return profiles.findById(ownerId).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tutor profile not found with id " + ownerId));
    }

    private List<TutoringOfferResponse> toResponses(List<TutoringOffer> found) {
        return found.stream().map(this::toResponse).toList();
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                Tags.sorted(offer.getTopicTags()), offer.getOwner().getId());
    }
}
