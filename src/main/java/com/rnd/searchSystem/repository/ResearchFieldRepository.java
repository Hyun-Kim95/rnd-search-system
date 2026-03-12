package com.rnd.searchSystem.repository;

import com.rnd.searchSystem.domain.ResearchField;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResearchFieldRepository extends JpaRepository<ResearchField, Long> {
    Optional<ResearchField> findByNameAndParentIsNull(String name);

    Optional<ResearchField> findByNameAndParent(String name, ResearchField parent);
}
