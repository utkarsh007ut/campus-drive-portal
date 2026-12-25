package com.campusdrive.portal.service;

import com.campusdrive.portal.dto.AchievementRequest;
import com.campusdrive.portal.dto.AchievementResponse;
import com.campusdrive.portal.entity.Achievement;
import com.campusdrive.portal.entity.Student;
import com.campusdrive.portal.repository.AchievementRepository;
import com.campusdrive.portal.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AchievementService {

    private final AchievementRepository achievementRepository;
    private final StudentRepository studentRepository;
    private final AuthorizationService authorizationService;

    public AchievementService(AchievementRepository achievementRepository,
                              StudentRepository studentRepository,
                              AuthorizationService authorizationService) {
        this.achievementRepository = achievementRepository;
        this.studentRepository = studentRepository;
        this.authorizationService = authorizationService;
    }

    public List<AchievementResponse> listAchievementsForStudent(Long studentId, Long requesterId, String role) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentAccess(student, requesterId, role);
        return achievementRepository.findByStudentId(studentId).stream()
                .map(AchievementResponse::new)
                .toList();
    }

    @Transactional
    public AchievementResponse addAchievement(Long studentId, Long requesterId, String role,
                                              AchievementRequest req) {
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        Achievement achievement = new Achievement();
        achievement.setStudent(student);
        achievement.setTitle(req.getTitle());
        achievement.setCategory(req.getCategory());
        achievement.setOrganization(req.getOrganization());
        achievement.setAchievementDate(req.getAchievementDate());
        achievement.setDescription(req.getDescription());
        achievement.setSupportingUrl(req.getSupportingUrl());
        return new AchievementResponse(achievementRepository.save(achievement));
    }

    @Transactional
    public AchievementResponse updateAchievement(Long achievementId, Long studentId, Long requesterId, String role,
                                                 AchievementRequest req) {
        Achievement achievement = achievementRepository.findById(achievementId)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));
        if (!achievement.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Achievement does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);

        achievement.setTitle(req.getTitle());
        achievement.setCategory(req.getCategory());
        achievement.setOrganization(req.getOrganization());
        achievement.setAchievementDate(req.getAchievementDate());
        achievement.setDescription(req.getDescription());
        achievement.setSupportingUrl(req.getSupportingUrl());
        return new AchievementResponse(achievementRepository.save(achievement));
    }

    @Transactional
    public void deleteAchievement(Long achievementId, Long studentId, Long requesterId, String role) {
        Achievement achievement = achievementRepository.findById(achievementId)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));
        if (!achievement.getStudent().getId().equals(studentId)) {
            throw new IllegalArgumentException("Achievement does not belong to this student");
        }
        Student student = authorizationService.requireStudent(studentId);
        requireStudentOwns(student, requesterId, role);
        achievementRepository.delete(achievement);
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
