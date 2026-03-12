package com.rnd.searchSystem.web;

import com.rnd.searchSystem.domain.Project;
import com.rnd.searchSystem.service.ExportService;
import com.rnd.searchSystem.service.ProjectService;
import com.rnd.searchSystem.web.dto.ProjectDtos.ProjectDetail;
import com.rnd.searchSystem.web.dto.ProjectDtos.ProjectListItem;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final ExportService exportService;

    @GetMapping
    public Page<ProjectListItem> searchProjects(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long ministryId,
            @RequestParam(required = false) Long agencyId,
            @RequestParam(required = false) Long fieldId,
            @RequestParam(required = false) Long programTypeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Sort sort = Sort.by(Sort.Direction.DESC, "year")
                .and(Sort.by(Sort.Direction.ASC, "projectName"));
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Project> result = projectService.searchProjects(
                year,
                ministryId,
                agencyId,
                fieldId,
                programTypeId,
                keyword,
                pageable
        );

        List<ProjectListItem> content = result.getContent().stream()
                .map(ProjectListItem::from)
                .toList();

        return new PageImpl<>(content, pageable, result.getTotalElements());
    }

    @GetMapping("/{id}")
    public ProjectDetail getProject(@PathVariable Long id) {
        Project project = projectService.getProject(id);
        return ProjectDetail.from(project);
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long ministryId,
            @RequestParam(required = false) Long agencyId,
            @RequestParam(required = false) Long fieldId,
            @RequestParam(required = false) Long programTypeId,
            @RequestParam(required = false) String keyword
    ) {
        // 모든 결과를 엑셀로 – 필요시 제한/스트리밍으로 확장 가능
        Page<Project> page = projectService.searchProjects(
                year, ministryId, agencyId, fieldId, programTypeId, keyword,
                PageRequest.of(0, Integer.MAX_VALUE, Sort.by(Sort.Direction.DESC, "year")
                        .and(Sort.by(Sort.Direction.ASC, "projectName")))
        );

        byte[] bytes = exportService.exportProjectsToExcel(page.getContent());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=projects.xlsx");

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }

    @GetMapping("/{id}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        Project project = projectService.getProject(id);
        byte[] bytes = exportService.exportProjectToPdf(project);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=project-" + id + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }
}

