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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
            @RequestParam(required = false) List<Long> ids,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long ministryId,
            @RequestParam(required = false) Long agencyId,
            @RequestParam(required = false) Long fieldId,
            @RequestParam(required = false) Long programTypeId,
            @RequestParam(required = false) String keyword
    ) {
        List<Project> toExport;
        if (ids != null && !ids.isEmpty()) {
            toExport = projectService.getProjectsByIds(ids);
        } else {
            Page<Project> page = projectService.searchProjects(
                    year, ministryId, agencyId, fieldId, programTypeId, keyword,
                    PageRequest.of(0, Integer.MAX_VALUE, Sort.by(Sort.Direction.DESC, "year")
                            .and(Sort.by(Sort.Direction.ASC, "projectName")))
            );
            toExport = page.getContent();
        }

        byte[] bytes = exportService.exportProjectsToExcel(toExport);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "RND_목록_" + timestamp + ".xlsx";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + sanitizeForAsciiFilename(filename) + "\"; filename*=UTF-8''" + encoded);

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdfList(@RequestParam(required = false) List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        List<Project> projects = projectService.getProjectsByIds(ids);
        if (projects.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] bytes = exportService.exportProjectsToPdf(projects);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "RND_목록_" + timestamp + ".pdf";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + sanitizeForAsciiFilename(filename) + "\"; filename*=UTF-8''" + encoded);
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @GetMapping("/{id}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        Project project = projectService.getProject(id);
        byte[] bytes = exportService.exportProjectToPdf(project);

        String filename = buildPdfFilename(project);
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + sanitizeForAsciiFilename(filename) + "\"; filename*=UTF-8''" + encoded);

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }

    /** PDF 파일명: 연도 + 사업명 + 출력날짜 */
    private String buildPdfFilename(Project project) {
        String year = project.getYear() != null ? String.valueOf(project.getYear()) : "";
        String name = project.getProjectName() != null ? project.getProjectName().trim() : "";
        if (name.isEmpty()) name = "사업";
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return year + "_" + sanitizeForFilename(name) + "_" + timestamp + ".pdf";
    }

    private String sanitizeForFilename(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    private String sanitizeForAsciiFilename(String s) {
        if (s == null) return "download.pdf";
        // RFC 상 filename은 ASCII-only 여야 해서, 비 ASCII 문자는 모두 제거/치환
        String ascii = s.replaceAll("[^\\x20-\\x7E]", "_").trim();
        if (ascii.isEmpty()) return "download.pdf";
        return ascii;
    }
}

