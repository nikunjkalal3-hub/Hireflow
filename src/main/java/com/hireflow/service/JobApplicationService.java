package com.hireflow.service;
import com.hireflow.dto.JobApplicationRequestDTO;
import com.hireflow.dto.JobApplicationResponseDTO;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.JobApplication;
import com.hireflow.entity.User;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.mapper.JobApplicationMapper;
import com.hireflow.repository.JobApplicationRepository;
import com.hireflow.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class JobApplicationService {

    private final JobApplicationRepository repository;
    private final UserRepository userRepository;

    public JobApplicationService(
            JobApplicationRepository repository,
            UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    // Get currently authenticated user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // Find an application belonging to the current user
    private JobApplication getUserApplication(Long id, User user) {

        return repository.findByIdAndUser(id, user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Application not found with id: " + id));
    }

    // 1. Create Application
    public JobApplicationResponseDTO createApplication(
            JobApplicationRequestDTO requestDTO) {

        User user = getCurrentUser();

        JobApplication entity =
                JobApplicationMapper.toEntity(requestDTO);

        entity.setUser(user);

        JobApplication savedEntity = repository.save(entity);

        return JobApplicationMapper.toResponseDTO(savedEntity);
    }

    // 2. Get All Applications
    public List<JobApplicationResponseDTO> getAllApplications() {

        User user = getCurrentUser();

        return repository.findAllByUser(user).stream()
                .map(JobApplicationMapper::toResponseDTO)
                .toList();
    }

    // 3. Get Application by ID
    public JobApplicationResponseDTO getApplicationById(Long id) {

        User user = getCurrentUser();

        JobApplication entity = getUserApplication(id, user);

        return JobApplicationMapper.toResponseDTO(entity);
    }

    // 4. Update Application
    public JobApplicationResponseDTO updateApplication(
            Long id, JobApplicationRequestDTO requestDTO) {

        User user = getCurrentUser();

        JobApplication existingEntity =
                getUserApplication(id, user);

        existingEntity.setCompanyName(requestDTO.getCompanyName());
        existingEntity.setJobTitle(requestDTO.getJobTitle());
        existingEntity.setLocation(requestDTO.getLocation());
        existingEntity.setStatus(parseStatus(requestDTO.getStatus()));
        JobApplication updatedEntity =
                repository.save(existingEntity);

        return JobApplicationMapper.toResponseDTO(updatedEntity);
    }

    // 5. Delete Application
    public void deleteApplication(Long id) {

        User user = getCurrentUser();

        JobApplication entity = getUserApplication(id, user);

        repository.delete(entity);
    }

    // 6. Filter by Status
    // 6. Filter by Status
    public List<JobApplicationResponseDTO> getApplicationsByStatus(
            String status) {

        User user = getCurrentUser();

        ApplicationStatus applicationStatus = parseStatus(status);

        return repository.findByStatusAndUser(applicationStatus, user)
                .stream()
                .map(JobApplicationMapper::toResponseDTO)
                .toList();
    }

    // 7. Filter by Status and Location
    public List<JobApplicationResponseDTO> getApplicationsByStatusAndLocation(
            String status, String location) {

        User user = getCurrentUser();

        ApplicationStatus applicationStatus =
                ApplicationStatus.valueOf(status.trim().toUpperCase());

        return repository.findByStatusAndLocationAndUser(
                        applicationStatus, location, user)
                .stream()
                .map(JobApplicationMapper::toResponseDTO)
                .toList();
    }

    // 8. Pagination and Dynamic Sorting
    public Page<JobApplicationResponseDTO> getApplicationsWithPagination(
            int page, int size, String sortBy, String direction) {

        User user = getCurrentUser();

        List<String> allowedFields =
                List.of("id", "companyName", "jobTitle", "location", "status");

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field: '" + sortBy +
                            "'. Allowed fields are: " + allowedFields);
        }

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page must be >= 0");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        if (!direction.equalsIgnoreCase("asc") &&
                !direction.equalsIgnoreCase("desc")) {
            throw new IllegalArgumentException(
                    "Direction must be either asc or desc");
        }

        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending().and(Sort.by("id").ascending())
                : Sort.by(sortBy).ascending().and(Sort.by("id").ascending());

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<JobApplication> entityPage =
                repository.findAllByUser(user, pageable);

        return entityPage.map(JobApplicationMapper::toResponseDTO);
    }

    // 9. Search by Company Name
    public List<JobApplicationResponseDTO> searchByCompanyName(
            String companyName) {

        User user = getCurrentUser();

        return repository
                .findByCompanyNameContainingIgnoreCaseAndUser(
                        companyName, user)
                .stream()
                .map(JobApplicationMapper::toResponseDTO)
                .toList();
    }

    // 10. Search by Job Title
    public List<JobApplicationResponseDTO> searchByJobTitle(
            String jobTitle) {


        User user = getCurrentUser();

        return repository
                .findByJobTitleContainingIgnoreCaseAndUser(
                        jobTitle, user)
                .stream()
                .map(JobApplicationMapper::toResponseDTO)
                .toList();
    }
    private ApplicationStatus parseStatus(String status) {
        try {
            return ApplicationStatus.valueOf(
                    status.trim().toUpperCase()
            );
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid status. Allowed values: APPLIED, INTERVIEW, OFFERED, REJECTED, WITHDRAWN"
            );
        }
    }
}
