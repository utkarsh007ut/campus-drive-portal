package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.StudentSkillRequest;
import com.campusdrive.portal.dto.StudentSkillResponse;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.entity.StudentSkill;
import com.campusdrive.portal.repository.StudentRepository;
import com.campusdrive.portal.repository.StudentSkillRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SkillService {

    private final StudentSkillRepository skillRepository;
    private final StudentRepository studentRepository;
    private final AuthorizationService authorizationService;

    public SkillService(StudentSkillRepository skillRepository,
                        StudentRepository studentRepository,
                        AuthorizationService authorizationService) {
        this.skillRepository = skillRepository;
        this.studentRepository = studentRepository;
        this.authorizationService = authorizationService;
    }

    public List<StudentSkillResponse> listSkillsForStudent(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentAccess(student, requesterId, role);
        return skillRepository.findByStudentId(studentId).stream()
                .map(StudentSkillResponse::new)
                .toList();
    }

    @Transactional
    public StudentSkillResponse addSkill(Long studentId, Long requesterId, String role, StudentSkillRequest req) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        if (skillRepository.existsByStudentIdAndSkillNameIgnoreCase(studentId, req.getSkillName())) {
            throw new IllegalArgumentException("Skill already exists for this student");
        }

        StudentSkill skill = new StudentSkill();
        skill.setStudent(student);
        skill.setSkillName(req.getSkillName().trim());
        skill.setCategory(req.getCategory());
        skill.setProficiencyLevel(req.getProficiencyLevel());
        skill.setExperienceMonths(req.getExperienceMonths());
        return new StudentSkillResponse(skillRepository.save(skill));
    }

    @Transactional
    public StudentSkillResponse updateSkill(Long skillId, Long studentId, Long requesterId, String role,
                                            StudentSkillRequest req) {
        StudentSkill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new IllegalArgumentException("Skill not found"));
        if (!skill.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Skill does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        if (skillRepository.existsByStudentIdAndSkillNameIgnoreCase(studentId, req.getSkillName())
                && !skill.getSkillName().equalsIgnoreCase(req.getSkillName())) {
            throw new IllegalArgumentException("Skill already exists for this student");
        }

        skill.setSkillName(req.getSkillName().trim());
        skill.setCategory(req.getCategory());
        skill.setProficiencyLevel(req.getProficiencyLevel());
        skill.setExperienceMonths(req.getExperienceMonths());
        return new StudentSkillResponse(skillRepository.save(skill));
    }

    @Transactional
    public void deleteSkill(Long skillId, Long studentId, Long requesterId, String role) {
        StudentSkill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new IllegalArgumentException("Skill not found"));
        if (!skill.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Skill does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);
        skillRepository.delete(skill);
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
