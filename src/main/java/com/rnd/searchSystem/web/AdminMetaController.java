package com.rnd.searchSystem.web;

import com.rnd.searchSystem.domain.Agency;
import com.rnd.searchSystem.domain.Ministry;
import com.rnd.searchSystem.domain.ProgramType;
import com.rnd.searchSystem.domain.ResearchField;
import com.rnd.searchSystem.repository.AgencyRepository;
import com.rnd.searchSystem.repository.MinistryRepository;
import com.rnd.searchSystem.repository.ProgramTypeRepository;
import com.rnd.searchSystem.repository.ResearchFieldRepository;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/meta/manage")
@RequiredArgsConstructor
public class AdminMetaController {

    private final MinistryRepository ministryRepository;
    private final AgencyRepository agencyRepository;
    private final ResearchFieldRepository researchFieldRepository;
    private final ProgramTypeRepository programTypeRepository;

    // 부처
    @GetMapping("/ministries")
    public List<Ministry> listMinistries() {
        return ministryRepository.findAll();
    }

    @PostMapping("/ministries")
    public Ministry createMinistry(@RequestBody SimpleNameRequest req) {
        Ministry m = new Ministry();
        m.setName(req.name());
        m.setUseYn("Y");
        return ministryRepository.save(m);
    }

    @PutMapping("/ministries/{id}")
    public Ministry updateMinistry(@PathVariable Long id, @RequestBody SimpleNameRequest req) {
        Ministry m = ministryRepository.findById(id).orElseThrow();
        m.setName(req.name());
        return ministryRepository.save(m);
    }

    @DeleteMapping("/ministries/{id}")
    public void disableMinistry(@PathVariable Long id) {
        Ministry m = ministryRepository.findById(id).orElseThrow();
        m.setUseYn("N");
        ministryRepository.save(m);
    }

    // 기관
    @GetMapping("/agencies")
    public List<Agency> listAgencies() {
        return agencyRepository.findAll();
    }

    // 분야
    @GetMapping("/fields")
    public List<ResearchField> listFields() {
        return researchFieldRepository.findAll();
    }

    // 사업유형
    @GetMapping("/program-types")
    public List<ProgramType> listProgramTypes() {
        return programTypeRepository.findAll();
    }

    public record SimpleNameRequest(@NotBlank String name) {
    }
}

