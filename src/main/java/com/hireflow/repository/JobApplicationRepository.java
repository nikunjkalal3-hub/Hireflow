package com.hireflow.repository;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.JobApplication;
import com.hireflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long> {

    // Find all applications belonging to a user
    List<JobApplication> findAllByUser(User user);

    // Find a specific application belonging to a user
    Optional<JobApplication> findByIdAndUser(Long id, User user);

    // Filter applications by status for a specific user
    List<JobApplication> findByStatusAndUser(
            ApplicationStatus status, User user);

    // Filter by status and location for a specific user
    List<JobApplication> findByStatusAndLocationAndUser(
            ApplicationStatus status, String location, User user);

    // Pagination for a specific user
    Page<JobApplication> findAllByUser(
            User user, Pageable pageable);

    // Search by company name for a specific user
    List<JobApplication> findByCompanyNameContainingIgnoreCaseAndUser(
            String companyName, User user);

    // Search by job title for a specific user
    List<JobApplication> findByJobTitleContainingIgnoreCaseAndUser(
            String jobTitle, User user);
}
