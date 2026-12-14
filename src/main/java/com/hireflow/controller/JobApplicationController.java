package com.hireflow.controller;

import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.JobApplicationRequestDTO;
import com.hireflow.dto.JobApplicationResponseDTO;
import com.hireflow.service.JobApplicationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class JobApplicationController {

    private final JobApplicationService service;

    // Constructor-based Dependency Injection
    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    // 1. Create Application
    @PostMapping
    public ResponseEntity<ApiResponse<JobApplicationResponseDTO>> createApplication(
            @Valid @RequestBody JobApplicationRequestDTO requestDTO) {

        JobApplicationResponseDTO created = service.createApplication(requestDTO);
        ApiResponse<JobApplicationResponseDTO> response = new ApiResponse<>(
                true, "Application created successfully", created
        );
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // 2. Get All Applications
    @GetMapping
    public ResponseEntity<ApiResponse<List<JobApplicationResponseDTO>>> getAllApplications() {
        List<JobApplicationResponseDTO> applications = service.getAllApplications();
        ApiResponse<List<JobApplicationResponseDTO>> response = new ApiResponse<>(
                true, "Applications retrieved successfully", applications
        );
        return ResponseEntity.ok(response);
    }

    // 3. Get Application by ID
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobApplicationResponseDTO>> getApplicationById(@PathVariable Long id) {
        JobApplicationResponseDTO application = service.getApplicationById(id);
        ApiResponse<JobApplicationResponseDTO> response = new ApiResponse<>(
                true, "Application retrieved successfully", application
        );
        return ResponseEntity.ok(response);
    }

    // 4. Update Application
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<JobApplicationResponseDTO>> updateApplication(
            @PathVariable Long id,
            @Valid @RequestBody JobApplicationRequestDTO requestDTO) {

        JobApplicationResponseDTO updated = service.updateApplication(id, requestDTO);
        ApiResponse<JobApplicationResponseDTO> response = new ApiResponse<>(
                true, "Application updated successfully", updated
        );
        return ResponseEntity.ok(response);
    }

    // 5. Delete Application
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteApplication(@PathVariable Long id) {
        service.deleteApplication(id);
        ApiResponse<Void> response = new ApiResponse<>(
                true, "Application deleted successfully", null
        );
        return ResponseEntity.ok(response);
    }

    // 6. Filter by Status and/or Location
    @GetMapping("/filter")
    public ResponseEntity<ApiResponse<List<JobApplicationResponseDTO>>> filterApplications(
            @RequestParam String status,
            @RequestParam(required = false) String location) {

        List<JobApplicationResponseDTO> result;
        if (location != null && !location.isEmpty()) {
            result = service.getApplicationsByStatusAndLocation(status, location);
        } else {
            result = service.getApplicationsByStatus(status);
        }

        ApiResponse<List<JobApplicationResponseDTO>> response = new ApiResponse<>(
                true, "Filtered applications retrieved successfully", result
        );
        return ResponseEntity.ok(response);
    }

    // 7. Pagination and Dynamic Sorting
    @GetMapping("/page")
    public ResponseEntity<ApiResponse<Page<JobApplicationResponseDTO>>> getApplicationsWithPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "companyName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        Page<JobApplicationResponseDTO> applicationPage = service.getApplicationsWithPagination(
                page, size, sortBy, direction
        );

        ApiResponse<Page<JobApplicationResponseDTO>> response = new ApiResponse<>(
                true, "Paginated applications retrieved successfully", applicationPage
        );
        return ResponseEntity.ok(response);
    }

    // 8. Search by Company Name (Partial match, case-insensitive)
    @GetMapping("/search/company")
    public ResponseEntity<ApiResponse<List<JobApplicationResponseDTO>>> searchByCompanyName(
            @RequestParam String name) {

        List<JobApplicationResponseDTO> results = service.searchByCompanyName(name);
        ApiResponse<List<JobApplicationResponseDTO>> response = new ApiResponse<>(
                true, "Company search results retrieved successfully", results
        );
        return ResponseEntity.ok(response);
    }

    // 9. Search by Job Title (Partial match, case-insensitive)
    @GetMapping("/search/job-title")
    public ResponseEntity<ApiResponse<List<JobApplicationResponseDTO>>> searchByJobTitle(
            @RequestParam String title) {

        List<JobApplicationResponseDTO> results = service.searchByJobTitle(title);
        ApiResponse<List<JobApplicationResponseDTO>> response = new ApiResponse<>(
                true, "Job title search results retrieved successfully", results
        );
        return ResponseEntity.ok(response);
    }
}