package com.rnd.searchSystem.repository;

import com.rnd.searchSystem.domain.ProgramType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProgramTypeRepository extends JpaRepository<ProgramType, Long> {
    Optional<ProgramType> findByName(String name);
}
