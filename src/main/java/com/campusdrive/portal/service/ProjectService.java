package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.ProjectRequest;
import com.campusdrive.portal.dto.ProjectResponse;
import com.campusdrive.portal.entity.Project;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.ProjectRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final StudentRepository studentRepository;
    private final AuthorizationService authorizationService;

    public ProjectService(ProjectRepository projectRepository,
                          StudentRepository studentRepository,
                          AuthorizationService authorizationService) {
        this.projectRepository = projectRepository;
        this.studentRepository = studentRepository;
        this.authorizationService = authorizationService;
    }

    public List<ProjectResponse> listProjectsForStudent(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentAccess(student, requesterId, role);
        return projectRepository.findByStudentId(studentId).stream()
                .map(ProjectResponse::new)
                .toList();
    }

    @Transactional
    public ProjectResponse addProject(Long studentId, Long requesterId, String role, ProjectRequest req) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        Project project = new Project();
        project.setStudent(student);
        project.setTitle(req.getTitle());
        project.setDescription(req.getDescription());
        project.setTechnologiesUsed(req.getTechnologiesUsed());
        project.setProjectType(req.getProjectType());
        project.setContribution(req.getContribution());
        project.setStartDate(req.getStartDate());
        project.setCompletionDate(req.getCompletionDate());
        project.setGithubUrl(req.getGithubUrl());
        project.setLiveDemoUrl(req.getLiveDemoUrl());
        project.setStatus(req.getStatus());
        return new ProjectResponse(projectRepository.save(project));
    }

    @Transactional
    public ProjectResponse updateProject(Long projectId, Long studentId, Long requesterId, String role,
                                         ProjectRequest req) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!project.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Project does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        project.setTitle(req.getTitle());
        project.setDescription(req.getDescription());
        project.setTechnologiesUsed(req.getTechnologiesUsed());
        project.setProjectType(req.getProjectType());
        project.setContribution(req.getContribution());
        project.setStartDate(req.getStartDate());
        project.setCompletionDate(req.getCompletionDate());
        project.setGithubUrl(req.getGithubUrl());
        project.setLiveDemoUrl(req.getLiveDemoUrl());
        project.setStatus(req.getStatus());
        return new ProjectResponse(projectRepository.save(project));
    }

    @Transactional
    public void deleteProject(Long projectId, Long studentId, Long requesterId, String role) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!project.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Project does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);
        projectRepository.delete(project);
    }

    private void requireStudentAccess(Student student, Long requesterId, String role) {
        if ("STUDENT".equals(role)) {
            if (!student.getId().equals(requesterId)) {
                throw new AccessDeniedException("Access denied");
            }
        } else if ("COLLEGE".equals(role)) {
            if (student.getCollege() == null || !student.getCollege().getId().equals(requesterId)) {
                throw new AccessDeniedException("Access denied");
            }
        } else {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireStudentOwns(Student student, Long requesterId, String role) {
        if (!"STUDENT".equals(role) || !student.getId().equals(requesterId)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
