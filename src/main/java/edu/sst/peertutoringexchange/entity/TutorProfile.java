package edu.sst.peertutoringexchange.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "tutor_profiles")
public class TutorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Stored in lower case, so the unique constraint also covers case variants. */
    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, length = 1000)
    private String bio;

    @ElementCollection
    @CollectionTable(name = "tutor_profile_subject_tags", joinColumns = @JoinColumn(name = "tutor_profile_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private Set<String> subjectTags = new LinkedHashSet<>();

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Set<String> getSubjectTags() {
        return subjectTags;
    }

    /** Updates the managed collection in place so Hibernate tracks the change. */
    public void setSubjectTags(Collection<String> tags) {
        subjectTags.clear();
        subjectTags.addAll(tags);
    }
}
