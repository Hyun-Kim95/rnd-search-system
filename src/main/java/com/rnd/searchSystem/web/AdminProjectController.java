package com.rnd.searchSystem.web;

import com.rnd.searchSystem.domain.Agency;
import com.rnd.searchSystem.domain.Ministry;
import com.rnd.searchSystem.domain.ProgramType;
import com.rnd.searchSystem.domain.Project;
import com.rnd.searchSystem.domain.ResearchField;
import com.rnd.searchSystem.repository.AgencyRepository;
import com.rnd.searchSystem.repository.MinistryRepository;
import com.rnd.searchSystem.repository.ProgramTypeRepository;
import com.rnd.searchSystem.repository.ProjectRepository;
import com.rnd.searchSystem.repository.ResearchFieldRepository;
import com.rnd.searchSystem.web.dto.AdminProjectDtos.CreateOrUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Objects;

@RestController
@RequestMapping("/api/projects/manage")
@RequiredArgsConstructor
public class AdminProjectController {

    private final ProjectRepository projectRepository;
    private final MinistryRepository ministryRepository;
    private final AgencyRepository agencyRepository;
    private final ResearchFieldRepository researchFieldRepository;
    private final ProgramTypeRepository programTypeRepository;

    @GetMapping
    public java.util.List<AdminProjectSummary> list() {
        // 관리자 화면에서는 전체 목록을 연도 내림차순으로 한 번에 내려준다.
        return projectRepository.findAll(Sort.by(Sort.Direction.DESC, "year"))
                .stream()
                .map(p -> new AdminProjectSummary(
                        p.getId(),
                        p.getYear(),
                        p.getProjectName(),
                        p.getSubprojectName(),
                        p.getStatus()
                ))
                .toList();
    }

    @PostMapping
    public Project create(@Valid @RequestBody CreateOrUpdateRequest req) {
        Project project = new Project();
        apply(req, project, true);
        return projectRepository.save(project);
    }

    @PutMapping("/{id}")
    public Project update(@PathVariable Long id, @Valid @RequestBody CreateOrUpdateRequest req) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + id));
        apply(req, project, false);
        return projectRepository.save(project);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + id));
        project.setStatus("INACTIVE");
        projectRepository.save(project);
    }

    private void apply(CreateOrUpdateRequest req, Project project, boolean isCreate) {
        Ministry ministry = ministryRepository.findById(req.getMinistryId())
                .orElseThrow(() -> new IllegalArgumentException("Ministry not found: " + req.getMinistryId()));
        Agency agency = agencyRepository.findById(req.getAgencyId())
                .orElseThrow(() -> new IllegalArgumentException("Agency not found: " + req.getAgencyId()));

        ResearchField field = null;
        if (req.getFieldId() != null) {
            field = researchFieldRepository.findById(req.getFieldId())
                    .orElseThrow(() -> new IllegalArgumentException("Field not found: " + req.getFieldId()));
        }

        ProgramType programType = null;
        if (req.getProgramTypeId() != null) {
            programType = programTypeRepository.findById(req.getProgramTypeId())
                    .orElseThrow(() -> new IllegalArgumentException("Program type not found: " + req.getProgramTypeId()));
        }

        project.setProjectCode(req.getProjectCode());
        project.setProjectName(req.getProjectName());
        project.setSubprojectName(req.getSubprojectName());
        project.setYear(req.getYear());
        project.setMinistry(ministry);
        project.setAgency(agency);
        project.setField(field);
        project.setProgramType(programType);
        project.setKeywords(req.getKeywords());
        project.setSummary(req.getSummary());
        project.setOriginalUrl(req.getOriginalUrl());

        LocalDateTime now = LocalDateTime.now();
        if (isCreate) {
            project.setCreatedAt(now);
            project.setStatus("ACTIVE");
        }
        project.setUpdatedAt(now);
    }

    /**
     * 엑셀 템플릿을 업로드하여 다수의 프로젝트를 일괄 등록한다.
     * 예상 컬럼 순서 (0-based):
     * 0: 연도
     * 1: 부처명
     * 2: 전담기관명
     * 3: 사업명
     * 4: 세부사업명
     * 5: 연구분야 대분류
     * 6: 연구분야 중분류
     * 7: 사업유형명
     * 8: 키워드
     * 9: 요약
     * 10: 원문 링크
     */
    @PostMapping("/upload-excel")
    public UploadResult uploadExcel(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("업로드된 파일이 없습니다.");
        }

        int totalRows = 0;
        int success = 0;
        int skipped = 0;

        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new IllegalArgumentException("엑셀 시트가 비어 있습니다.");
            }

            int lastRow = sheet.getLastRowNum();
            for (int i = 1; i <= lastRow; i++) { // 0번 행은 헤더라고 가정
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                totalRows++;

                try {
                    String yearStr = getStringCell(row.getCell(0));
                    String ministryName = getStringCell(row.getCell(1));
                    String agencyName = getStringCell(row.getCell(2));
                    String projectName = getStringCell(row.getCell(3));
                    String subprojectName = getStringCell(row.getCell(4));
                    String fieldMainName = getStringCell(row.getCell(5));
                    String fieldSubName = getStringCell(row.getCell(6));
                    String programTypeName = getStringCell(row.getCell(7));
                    String keywords = getStringCell(row.getCell(8));
                    String summary = getStringCell(row.getCell(9));
                    String originalUrl = getStringCell(row.getCell(10));

                    if (projectName == null || projectName.isBlank()) {
                        skipped++;
                        continue;
                    }

                    Integer year = null;
                    if (yearStr != null && !yearStr.isBlank()) {
                        year = Integer.parseInt(yearStr.replace(".0", "").trim());
                    }

                    final Ministry ministry;
                    if (ministryName != null && !ministryName.isBlank()) {
                        ministry = ministryRepository.findByName(ministryName.trim())
                                .orElseGet(() -> ministryRepository.save(
                                        Ministry.builder()
                                                .name(ministryName.trim())
                                                .useYn("Y")
                                                .build()
                                ));
                    } else {
                        ministry = null;
                    }

                    Agency agency = null;
                    if (agencyName != null && !agencyName.isBlank()) {
                        Agency baseAgency = agencyRepository.findByName(agencyName.trim())
                                .orElseGet(() -> {
                                    Agency a = Agency.builder()
                                            .name(agencyName.trim())
                                            .ministry(ministry)
                                            .useYn("Y")
                                            .build();
                                    return agencyRepository.save(a);
                                });
                        agency = baseAgency;
                    }

                    ResearchField field = null;
                    if (fieldMainName != null && !fieldMainName.isBlank()) {
                        ResearchField mainField = researchFieldRepository
                                .findByNameAndParentIsNull(fieldMainName.trim())
                                .orElseGet(() -> researchFieldRepository.save(
                                        ResearchField.builder()
                                                .name(fieldMainName.trim())
                                                .parent(null)
                                                .depth(1)
                                                .useYn("Y")
                                                .build()
                                ));

                        if (fieldSubName != null && !fieldSubName.isBlank()) {
                            field = researchFieldRepository
                                    .findByNameAndParent(fieldSubName.trim(), mainField)
                                    .orElseGet(() -> researchFieldRepository.save(
                                            ResearchField.builder()
                                                    .name(fieldSubName.trim())
                                                    .parent(mainField)
                                                    .depth(mainField.getDepth() + 1)
                                                    .useYn("Y")
                                                    .build()
                                    ));
                        } else {
                            field = mainField;
                        }
                    }

                    ProgramType programType = null;
                    if (programTypeName != null && !programTypeName.isBlank()) {
                        programType = programTypeRepository.findByName(programTypeName.trim())
                                .orElseGet(() -> programTypeRepository.save(
                                        ProgramType.builder()
                                                .name(programTypeName.trim())
                                                .useYn("Y")
                                                .build()
                                ));
                    }

                    Project project = new Project();
                    project.setProjectName(projectName);
                    project.setSubprojectName(Objects.requireNonNullElse(subprojectName, null));
                    project.setYear(year);
                    project.setMinistry(ministry);
                    project.setAgency(agency);
                    project.setField(field);
                    project.setProgramType(programType);
                    project.setKeywords(keywords);
                    project.setSummary(summary);
                    project.setOriginalUrl(originalUrl);

                    LocalDateTime now = LocalDateTime.now();
                    project.setCreatedAt(now);
                    project.setUpdatedAt(now);
                    project.setStatus("ACTIVE");

                    projectRepository.save(project);
                    success++;
                } catch (Exception e) {
                    skipped++;
                }
            }
        }

        return new UploadResult(totalRows, success, skipped);
    }

    private String getStringCell(Cell cell) {
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /**
     * 관리자 목록 화면에 필요한 최소 정보만 담는 DTO.
     */
    public record AdminProjectSummary(
            Long id,
            Integer year,
            String projectName,
            String subprojectName,
            String status
    ) {
    }

    public record UploadResult(
            int totalRows,
            int successCount,
            int skippedCount
    ) {
    }
}
