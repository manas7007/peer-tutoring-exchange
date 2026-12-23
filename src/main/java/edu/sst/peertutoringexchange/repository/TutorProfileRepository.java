package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    @Query(value = """
            select distinct p from TutorProfile p
            join p.subjectTags t
            where lower(t) = lower(:tag)
            """, countQuery = """
            select count(distinct p) from TutorProfile p
            join p.subjectTags t
            where lower(t) = lower(:tag)
            """)
    Page<TutorProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
