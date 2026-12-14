package com.hireflow.dto;

public class JobApplicationResponseDTO {

    private Long id;
    private String companyName;
    private String jobTitle;
    private String location;
    private String status;

    // Default Constructor
    public JobApplicationResponseDTO() {
    }

    // All-arguments Constructor
    public JobApplicationResponseDTO(Long id, String companyName, String jobTitle, String location, String status) {
        this.id = id;
        this.companyName = companyName;
        this.jobTitle = jobTitle;
        this.location = location;
        this.status = status;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}