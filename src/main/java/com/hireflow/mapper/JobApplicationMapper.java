
package com.hireflow.mapper;

import com.hireflow.dto.JobApplicationRequestDTO;
import com.hireflow.dto.JobApplicationResponseDTO;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.JobApplication;

public class JobApplicationMapper {

    // Request DTO -> Entity
    public static JobApplication toEntity(JobApplicationRequestDTO dto) {

        if (dto == null) {
            return null;
        }

        JobApplication entity = new JobApplication();

        entity.setCompanyName(dto.getCompanyName());
        entity.setJobTitle(dto.getJobTitle());
        entity.setLocation(dto.getLocation());

        entity.setStatus(
                ApplicationStatus.valueOf(
                        dto.getStatus().trim().toUpperCase()
                )
        );

        return entity;
    }

    // Entity -> Response DTO
    public static JobApplicationResponseDTO toResponseDTO(
            JobApplication entity) {

        if (entity == null) {
            return null;
        }

        JobApplicationResponseDTO dto =
                new JobApplicationResponseDTO();

        dto.setId(entity.getId());
        dto.setCompanyName(entity.getCompanyName());
        dto.setJobTitle(entity.getJobTitle());
        dto.setLocation(entity.getLocation());

        dto.setStatus(entity.getStatus().name());

        return dto;
    }
}
