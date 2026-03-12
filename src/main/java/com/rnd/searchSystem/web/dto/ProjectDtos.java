package com.rnd.searchSystem.web.dto;

import com.rnd.searchSystem.domain.Project;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ProjectDtos {

    @Value
    @Builder
    public static class ProjectListItem {
        Long id;
        Integer year;
        String projectName;
        String subprojectName;
        String ministryName;
        String agencyName;
        String fieldName;
        String programTypeName;

        public static ProjectListItem from(Project project) {
            return ProjectListItem.builder()
                    .id(project.getId())
                    .year(project.getYear())
                    .projectName(project.getProjectName())
                    .subprojectName(project.getSubprojectName())
                    .ministryName(project.getMinistry() != null ? project.getMinistry().getName() : null)
                    .agencyName(project.getAgency() != null ? project.getAgency().getName() : null)
                    .fieldName(project.getField() != null ? project.getField().getName() : null)
                    .programTypeName(project.getProgramType() != null ? project.getProgramType().getName() : null)
                    .build();
        }
    }

    @Value
    @Builder
    public static class ProjectDetail {
        Long id;
        String projectCode;
        Integer year;
        String projectName;
        String subprojectName;
        Long ministryId;
        String ministryName;
        Long agencyId;
        String agencyName;
        Long fieldId;
        String fieldName;
        Long programTypeId;
        String programTypeName;
        String keywords;
        String summary;
        String originalUrl;

        public static ProjectDetail from(Project project) {
            return ProjectDetail.builder()
                    .id(project.getId())
                    .projectCode(project.getProjectCode())
                    .year(project.getYear())
                    .projectName(project.getProjectName())
                    .subprojectName(project.getSubprojectName())
                    .ministryId(project.getMinistry() != null ? project.getMinistry().getId() : null)
                    .ministryName(project.getMinistry() != null ? project.getMinistry().getName() : null)
                    .agencyId(project.getAgency() != null ? project.getAgency().getId() : null)
                    .agencyName(project.getAgency() != null ? project.getAgency().getName() : null)
                    .fieldId(project.getField() != null ? project.getField().getId() : null)
                    .fieldName(project.getField() != null ? project.getField().getName() : null)
                    .programTypeId(project.getProgramType() != null ? project.getProgramType().getId() : null)
                    .programTypeName(project.getProgramType() != null ? project.getProgramType().getName() : null)
                    .keywords(project.getKeywords())
                    .summary(project.getSummary())
                    .originalUrl(project.getOriginalUrl())
                    .build();
        }
    }
}

