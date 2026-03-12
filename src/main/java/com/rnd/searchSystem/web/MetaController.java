package com.rnd.searchSystem.web;

import com.rnd.searchSystem.repository.AgencyRepository;
import com.rnd.searchSystem.repository.MinistryRepository;
import com.rnd.searchSystem.repository.ProgramTypeRepository;
import com.rnd.searchSystem.repository.ResearchFieldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/meta")
@RequiredArgsConstructor
public class MetaController {

    private final MinistryRepository ministryRepository;
    private final AgencyRepository agencyRepository;
    private final ResearchFieldRepository researchFieldRepository;
    private final ProgramTypeRepository programTypeRepository;

    @GetMapping("/ministries")
    public List<SimpleCodeDto> getMinistries() {
        return ministryRepository.findAll().stream()
                .map(m -> new SimpleCodeDto(m.getId(), m.getName()))
                .collect(Collectors.toList());
    }

    @GetMapping("/agencies")
    public List<SimpleCodeDto> getAgencies(@RequestParam(required = false) Long ministryId) {
        return agencyRepository.findAll().stream()
                .filter(a -> ministryId == null || (a.getMinistry() != null && a.getMinistry().getId().equals(ministryId)))
                .map(a -> new SimpleCodeDto(a.getId(), a.getName()))
                .collect(Collectors.toList());
    }

    @GetMapping("/fields")
    public List<SimpleCodeDto> getFields(@RequestParam(required = false) Long parentId) {
        return researchFieldRepository.findAll().stream()
                .filter(f -> parentId == null
                        ? f.getParent() == null
                        : (f.getParent() != null && f.getParent().getId().equals(parentId)))
                .map(f -> new SimpleCodeDto(f.getId(), f.getName()))
                .collect(Collectors.toList());
    }

    @GetMapping("/program-types")
    public List<SimpleCodeDto> getProgramTypes() {
        return programTypeRepository.findAll().stream()
                .map(p -> new SimpleCodeDto(p.getId(), p.getName()))
                .collect(Collectors.toList());
    }

    public record SimpleCodeDto(Long id, String name) {
    }
}

