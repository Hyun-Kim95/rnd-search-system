package com.rnd.searchSystem.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Value;

@Value
public class AdminProjectDtos {

    @Value
    public static class CreateOrUpdateRequest {
        String projectCode;

        @NotBlank
        String projectName;

        String subprojectName;

        @NotNull
        Integer year;

        @NotNull
        Long ministryId;

        @NotNull
        Long agencyId;

        Long fieldId;

        Long programTypeId;

        String keywords;

        String summary;

        String originalUrl;
    }
}

