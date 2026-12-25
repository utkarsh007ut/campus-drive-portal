package com.campusdrive.portal.repository;

import com.campusdrive.portal.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {

    List<StudentSkill> findByStudentId(Long studentId);

    @Query("select s from StudentSkill s where s.student.id = :studentId and lower(s.skillName) like lower(concat('%', :skill, '%'))")
    List<StudentSkill> findByStudentIdAndSkillNameContaining(@Param("studentId") Long studentId,
                                                              @Param("skill") String skill);

    boolean existsByStudentIdAndSkillNameIgnoreCase(Long studentId, String skillName);
}
