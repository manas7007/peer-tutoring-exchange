package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.exception.TutoringOfferNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        offer.setTitle(Inputs.text("title", request.title()));
        offer.setDescription(Inputs.text("description", request.description()));
        offer.setTopicTags(Inputs.tags("topicTags", request.topicTags()));
        return toResponse(offers.save(offer));
    }

    public TutoringOfferPageResponse findAll(int page, int size) {
        return toPageResponse(offers.findAll(Inputs.pageable(page, size)), page, size);
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        offer.setOwner(getOwner(request.ownerId()));
        offer.setTitle(Inputs.text("title", request.title()));
        offer.setDescription(Inputs.text("description", request.description()));
        offer.setTopicTags(Inputs.tags("topicTags", request.topicTags()));
        return toResponse(offers.save(offer));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.getOwnerId() != null) {
            offer.setOwner(getOwner(request.getOwnerId().orElseThrow()));
        }
        if (request.getTitle() != null) {
            offer.setTitle(Inputs.text("title", request.getTitle().orElseThrow()));
        }
        if (request.getDescription() != null) {
            offer.setDescription(Inputs.text("description", request.getDescription().orElseThrow()));
        }
        if (request.getTopicTags() != null) {
            offer.setTopicTags(Inputs.tags("topicTags", request.getTopicTags().orElseThrow()));
        }
        return toResponse(offers.save(offer));
    }

    public TutoringOfferPageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(
                offers.findDistinctByTag(Inputs.searchTag(tag), Inputs.pageable(page, size)), page, size);
    }

    /** An unknown owner is a 404; a known owner without offers gives an empty page. */
    public TutoringOfferPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(offers.findByOwner_Id(ownerId, Inputs.pageable(page, size)), page, size);
    }

    private TutoringOffer getOffer(Long id) {
        return offers.findById(id).orElseThrow(() -> new TutoringOfferNotFoundException(id));
    }

    private TutorProfile getOwner(Long ownerId) {
        return profiles.findById(ownerId).orElseThrow(() -> new TutorProfileNotFoundException(ownerId));
    }

    /** With no matches, first and last are both true whichever page was requested. */
    private TutoringOfferPageResponse toPageResponse(Page<TutoringOffer> found, int page, int size) {
        return new TutoringOfferPageResponse(found.map(this::toResponse).getContent(), page, size,
                found.getTotalElements(), found.getTotalPages(),
                page == 0 || found.getTotalElements() == 0, page >= found.getTotalPages() - 1);
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                Inputs.sorted(offer.getTopicTags()), offer.getOwner().getId());
    }
}
