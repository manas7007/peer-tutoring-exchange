package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    @Query(value = """
            select distinct o from TutoringOffer o
            join o.topicTags t
            where lower(t) = lower(:tag)
            """, countQuery = """
            select count(distinct o) from TutoringOffer o
            join o.topicTags t
            where lower(t) = lower(:tag)
            """)
    Page<TutoringOffer> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<TutoringOffer> findByOwner_Id(Long ownerId, Pageable pageable);
}
