package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    @Query("""
            select distinct p from TutorProfile p
            join p.subjectTags t
            where lower(t) = lower(:tag)
            order by p.id
            """)
    List<TutorProfile> findDistinctByTag(@Param("tag") String tag);
}
