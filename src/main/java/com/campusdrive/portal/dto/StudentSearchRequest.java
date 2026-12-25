package com.campusdrive.portal.dto;

import lombok.Data;

@Data
public class StudentSearchRequest {
    private String name;
    private String branch;
    private String specialization;
    private Integer graduationYearMin;
    private Integer graduationYearMax;
    private Double minCgpa;
    private String skill;
    private Boolean placementAvailable;
    private String academicVerificationStatus;
    private int page = 0;
    private int size = 20;
    private String sortBy = "name";
    private String sortDir = "asc";
}
