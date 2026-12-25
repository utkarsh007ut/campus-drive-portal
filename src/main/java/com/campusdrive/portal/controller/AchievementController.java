package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.AchievementRequest;
import com.campusdrive.portal.dto.AchievementResponse;
import com.campusdrive.portal.service.AchievementService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/{studentId}/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public List<AchievementResponse> listAchievements(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return achievementService.listAchievementsForStudent(studentId, requesterId, role);
    }

    @PostMapping
    public AchievementResponse addAchievement(@PathVariable Long studentId, @Valid @RequestBody AchievementRequest req,
                                              Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return achievementService.addAchievement(studentId, requesterId, role, req);
    }

    @PutMapping("/{achievementId}")
    public AchievementResponse updateAchievement(@PathVariable Long studentId, @PathVariable Long achievementId,
                                                 @Valid @RequestBody AchievementRequest req, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return achievementService.updateAchievement(achievementId, studentId, requesterId, role, req);
    }

    @DeleteMapping("/{achievementId}")
    public void deleteAchievement(@PathVariable Long studentId, @PathVariable Long achievementId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        achievementService.deleteAchievement(achievementId, studentId, requesterId, role);
    }
}
