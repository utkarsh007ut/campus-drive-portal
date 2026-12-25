package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.ProjectRequest;
import com.campusdrive.portal.dto.ProjectResponse;
import com.campusdrive.portal.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/{studentId}/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponse> listProjects(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return projectService.listProjectsForStudent(studentId, requesterId, role);
    }

    @PostMapping
    public ProjectResponse addProject(@PathVariable Long studentId, @Valid @RequestBody ProjectRequest req,
                                      Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return projectService.addProject(studentId, requesterId, role, req);
    }

    @PutMapping("/{projectId}")
    public ProjectResponse updateProject(@PathVariable Long studentId, @PathVariable Long projectId,
                                         @Valid @RequestBody ProjectRequest req, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return projectService.updateProject(projectId, studentId, requesterId, role, req);
    }

    @DeleteMapping("/{projectId}")
    public void deleteProject(@PathVariable Long studentId, @PathVariable Long projectId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        projectService.deleteProject(projectId, studentId, requesterId, role);
    }
}
