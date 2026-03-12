package com.rnd.searchSystem.service;

import com.rnd.searchSystem.domain.Project;
import com.rnd.searchSystem.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;

    public Page<Project> searchProjects(
            Integer year,
            Long ministryId,
            Long agencyId,
            Long fieldId,
            Long programTypeId,
            String keyword,
            Pageable pageable
    ) {
        Specification<Project> spec = (root, query, cb) -> cb.conjunction();

        if (year != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("year"), year));
        }
        if (ministryId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ministry").get("id"), ministryId));
        }
        if (agencyId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("agency").get("id"), agencyId));
        }
        if (fieldId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("field").get("id"), fieldId));
        }
        if (programTypeId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("programType").get("id"), programTypeId));
        }
        if (StringUtils.hasText(keyword)) {
            String like = "%" + keyword.trim() + "%";
            spec = spec.and((root, query, cb) ->
                    cb.or(
                            cb.like(root.get("projectName"), like),
                            cb.like(root.get("subprojectName"), like),
                            cb.like(root.get("summary"), like),
                            cb.like(root.get("keywords"), like)
                    )
            );
        }

        return projectRepository.findAll(spec, pageable);
    }

    public Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + id));
    }
}

