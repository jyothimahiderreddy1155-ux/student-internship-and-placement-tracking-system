package com.campusplace.controller;

import com.campusplace.dto.student.StudentDtos.*;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.StudentProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentProfileService studentService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> getMyProfile(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.getMyProfile(actor));
    }

    @PutMapping("/me/basic")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> updateBasic(
            @Valid @RequestBody UpdateStudentBasicRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.updateBasic(req, actor));
    }

    @PutMapping("/{studentId}/academics")
    @PreAuthorize("hasAnyRole('STUDENT','PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<StudentProfileResponse> updateAcademics(
            @PathVariable Long studentId,
            @Valid @RequestBody UpdateAcademicsRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.updateAcademics(studentId, req, actor));
    }

    @PatchMapping("/{studentId}/academics/verify")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<StudentProfileResponse> verifyAcademics(
            @PathVariable Long studentId,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserPrincipal actor) {
        boolean verified = Boolean.TRUE.equals(body.getOrDefault("verified", true));
        return ResponseEntity.ok(studentService.verifyAcademics(studentId, verified, actor));
    }

    @PostMapping("/me/skills")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> addSkill(
            @Valid @RequestBody AddSkillRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.addSkill(req, actor));
    }

    @DeleteMapping("/me/skills/{skillId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> deleteSkill(
            @PathVariable Long skillId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.deleteSkill(skillId, actor));
    }

    @PostMapping("/me/certifications")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> addCertification(
            @Valid @RequestBody AddCertificationRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.addCertification(req, actor));
    }

    @DeleteMapping("/me/certifications/{certId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> deleteCertification(
            @PathVariable Long certId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.deleteCertification(certId, actor));
    }

    @PostMapping("/me/projects")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> addProject(
            @Valid @RequestBody AddProjectRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.addProject(req, actor));
    }

    @DeleteMapping("/me/projects/{projectId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentProfileResponse> deleteProject(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(studentService.deleteProject(projectId, actor));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<List<StudentProfileResponse>> listAll() {
        return ResponseEntity.ok(studentService.listAll());
    }

    @GetMapping("/{studentId}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN','RECRUITER')")
    public ResponseEntity<StudentProfileResponse> getById(@PathVariable Long studentId) {
        return ResponseEntity.ok(studentService.getById(studentId));
    }
}
