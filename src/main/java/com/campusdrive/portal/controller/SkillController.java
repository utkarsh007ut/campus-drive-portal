package com.campusdrive.portal.controller;

import com.campusdrive.portal.dto.StudentSkillRequest;
import com.campusdrive.portal.dto.StudentSkillResponse;
import com.campusdrive.portal.service.SkillService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/{studentId}/skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public List<StudentSkillResponse> listSkills(@PathVariable Long studentId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return skillService.listSkillsForStudent(studentId, requesterId, role);
    }

    @PostMapping
    public StudentSkillResponse addSkill(@PathVariable Long studentId, @Valid @RequestBody StudentSkillRequest req,
                                         Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return skillService.addSkill(studentId, requesterId, role, req);
    }

    @PutMapping("/{skillId}")
    public StudentSkillResponse updateSkill(@PathVariable Long studentId, @PathVariable Long skillId,
                                            @Valid @RequestBody StudentSkillRequest req, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        return skillService.updateSkill(skillId, studentId, requesterId, role, req);
    }

    @DeleteMapping("/{skillId}")
    public void deleteSkill(@PathVariable Long studentId, @PathVariable Long skillId, Authentication authentication) {
        Long requesterId = (Long) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("");
        skillService.deleteSkill(skillId, studentId, requesterId, role);
    }
}
