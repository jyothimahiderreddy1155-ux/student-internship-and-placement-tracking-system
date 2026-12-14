package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.student.StudentDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentProfileService {

    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final StudentSkillRepository skillRepository;
    private final CertificationRepository certificationRepository;
    private final ProjectRepository projectRepository;
    private final ResumeRepository resumeRepository;
    private final BranchRepository branchRepository;
    private final AcademicBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final EligibilityEngineService eligibilityEngineService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public StudentProfileResponse getMyProfile(UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getById(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public List<StudentProfileResponse> listAll() {
        return studentRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public StudentProfileResponse updateBasic(UpdateStudentBasicRequest req, UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        User user = student.getUser();
        user.setFullName(req.getFullName().trim());
        user.setPhone(req.getPhone());
        userRepository.save(user);

        if (req.getBranchId() != null) {
            student.setBranch(branchRepository.findById(req.getBranchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found")));
        }
        if (req.getBatchId() != null) {
            student.setBatch(batchRepository.findById(req.getBatchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Batch not found")));
        }
        student = studentRepository.save(student);
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse updateAcademics(Long studentId, UpdateAcademicsRequest req, UserPrincipal actor) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (actor.getRole() == RoleName.STUDENT && !student.getUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("Cannot edit another student's academics");
        }
        if (req.getActiveBacklogs() != null && req.getTotalBacklogs() != null
                && req.getActiveBacklogs() > req.getTotalBacklogs()) {
            throw new BusinessRuleException("Active backlogs cannot exceed total backlogs");
        }

        StudentAcademics acad = academicsRepository.findByStudent_Id(studentId)
                .orElse(StudentAcademics.builder().student(student).build());
        acad.setTenthPercentage(req.getTenthPercentage());
        acad.setTwelfthOrDiplomaPercentage(req.getTwelfthOrDiplomaPercentage());
        acad.setCgpa(req.getCgpa());
        acad.setActiveBacklogs(req.getActiveBacklogs());
        acad.setTotalBacklogs(req.getTotalBacklogs());
        if (actor.getRole() == RoleName.STUDENT) {
            acad.setIsVerified(false);
            acad.setVerifiedBy(null);
            acad.setVerifiedAt(null);
        }
        academicsRepository.save(acad);

        eligibilityEngineService.recalculateForStudent(studentId);
        auditLogService.log("STUDENT_ACADEMICS_UPDATED", "STUDENT", String.valueOf(studentId), null,
                "cgpa=" + req.getCgpa() + ",activeBacklogs=" + req.getActiveBacklogs());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse verifyAcademics(Long studentId, boolean verified, UserPrincipal actor) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        StudentAcademics acad = academicsRepository.findByStudent_Id(studentId)
                .orElse(StudentAcademics.builder().student(student).build());
        User verifier = userRepository.findById(actor.getId()).orElse(null);
        acad.setIsVerified(verified);
        acad.setVerifiedBy(verified ? verifier : null);
        acad.setVerifiedAt(verified ? LocalDateTime.now() : null);
        academicsRepository.save(acad);

        eligibilityEngineService.recalculateForStudent(studentId);
        auditLogService.log("STUDENT_ACADEMICS_VERIFICATION", "STUDENT", String.valueOf(studentId),
                null, "verified=" + verified);
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse addSkill(AddSkillRequest req, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        if (skillRepository.findByStudent_IdAndSkillNameIgnoreCase(student.getId(), req.getSkillName().trim()).isPresent()) {
            throw new ConflictException("Skill '" + req.getSkillName().trim() + "' is already in your profile");
        }
        skillRepository.save(StudentSkill.builder()
                .student(student)
                .skillName(req.getSkillName().trim())
                .proficiencyLevel(req.getProficiencyLevel())
                .yearsExperience(req.getYearsExperience() != null ? req.getYearsExperience() : BigDecimal.ZERO)
                .build());
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse deleteSkill(Long skillId, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        StudentSkill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
        if (!skill.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot delete another student's skill");
        }
        skillRepository.delete(skill);
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse addCertification(AddCertificationRequest req, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        certificationRepository.save(Certification.builder()
                .student(student)
                .title(req.getTitle().trim())
                .issuingOrganization(req.getIssuingOrganization().trim())
                .issueDate(req.getIssueDate())
                .expiryDate(req.getExpiryDate())
                .credentialUrl(req.getCredentialUrl())
                .build());
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse deleteCertification(Long certId, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        Certification cert = certificationRepository.findById(certId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification not found"));
        if (!cert.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot delete another student's certification");
        }
        certificationRepository.delete(cert);
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse addProject(AddProjectRequest req, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        projectRepository.save(Project.builder()
                .student(student)
                .title(req.getTitle().trim())
                .description(req.getDescription())
                .techStack(req.getTechStack())
                .projectUrl(req.getProjectUrl())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .build());
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    @Transactional
    public StudentProfileResponse deleteProject(Long projectId, UserPrincipal actor) {
        Student student = getStudentForActor(actor);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        if (!project.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot delete another student's project");
        }
        projectRepository.delete(project);
        eligibilityEngineService.recalculateForStudent(student.getId());
        return toResponse(student);
    }

    private Student getStudentForActor(UserPrincipal actor) {
        return studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ForbiddenException("Student profile not found"));
    }

    public StudentProfileResponse toResponse(Student s) {
        StudentAcademics acad = academicsRepository.findByStudent_Id(s.getId()).orElse(null);
        List<SkillDto> skills = skillRepository.findByStudent_Id(s.getId()).stream()
                .map(sk -> SkillDto.builder()
                        .id(sk.getId())
                        .skillName(sk.getSkillName())
                        .proficiencyLevel(sk.getProficiencyLevel())
                        .yearsExperience(sk.getYearsExperience())
                        .build()).toList();
        List<CertificationDto> certs = certificationRepository.findByStudent_Id(s.getId()).stream()
                .map(c -> CertificationDto.builder()
                        .id(c.getId())
                        .title(c.getTitle())
                        .issuingOrganization(c.getIssuingOrganization())
                        .issueDate(c.getIssueDate())
                        .expiryDate(c.getExpiryDate())
                        .credentialUrl(c.getCredentialUrl())
                        .build()).toList();
        List<ProjectDto> projects = projectRepository.findByStudent_Id(s.getId()).stream()
                .map(p -> ProjectDto.builder()
                        .id(p.getId())
                        .title(p.getTitle())
                        .description(p.getDescription())
                        .techStack(p.getTechStack())
                        .projectUrl(p.getProjectUrl())
                        .startDate(p.getStartDate())
                        .endDate(p.getEndDate())
                        .build()).toList();
        List<ResumeDto> resumes = resumeRepository.findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(s.getId()).stream()
                .map(r -> ResumeDto.builder()
                        .id(r.getId())
                        .title(r.getTitle())
                        .originalFilename(r.getOriginalFilename())
                        .fileSizeBytes(r.getFileSizeBytes())
                        .isPrimary(r.getIsPrimary())
                        .uploadedAt(r.getUploadedAt())
                        .build()).toList();

        int completion = calculateCompletion(s, acad, skills, projects, resumes);

        return StudentProfileResponse.builder()
                .id(s.getId())
                .userId(s.getUser().getId())
                .email(s.getUser().getEmail())
                .fullName(s.getUser().getFullName())
                .phone(s.getUser().getPhone())
                .rollNumber(s.getRollNumber())
                .branchId(s.getBranch().getId())
                .branchCode(s.getBranch().getCode())
                .branchName(s.getBranch().getName())
                .batchId(s.getBatch().getId())
                .graduationYear(s.getBatch().getGraduationYear())
                .batchLabel(s.getBatch().getLabel())
                .placementStatus(s.getPlacementStatus())
                .placedCompanyName(s.getPlacedOpportunity() != null ? s.getPlacedOpportunity().getCompany().getName() : null)
                .placedOpportunityTitle(s.getPlacedOpportunity() != null ? s.getPlacedOpportunity().getTitle() : null)
                .profileCompletionPercent(completion)
                .academics(acad == null ? null : AcademicsDto.builder()
                        .tenthPercentage(acad.getTenthPercentage())
                        .twelfthOrDiplomaPercentage(acad.getTwelfthOrDiplomaPercentage())
                        .cgpa(acad.getCgpa())
                        .activeBacklogs(acad.getActiveBacklogs())
                        .totalBacklogs(acad.getTotalBacklogs())
                        .isVerified(acad.getIsVerified())
                        .verifiedAt(acad.getVerifiedAt())
                        .build())
                .skills(skills)
                .certifications(certs)
                .projects(projects)
                .resumes(resumes)
                .build();
    }

    private int calculateCompletion(Student s, StudentAcademics acad, List<?> skills, List<?> projects, List<?> resumes) {
        int score = 0;
        if (s.getUser().getPhone() != null && !s.getUser().getPhone().isBlank()) score += 10;
        if (acad != null) {
            if (acad.getTenthPercentage() != null) score += 15;
            if (acad.getTwelfthOrDiplomaPercentage() != null) score += 15;
            if (acad.getCgpa() != null) score += 20;
            if (acad.getActiveBacklogs() != null) score += 10;
        }
        if (!skills.isEmpty()) score += 10;
        if (!projects.isEmpty()) score += 10;
        if (!resumes.isEmpty()) score += 10;
        return Math.min(100, score);
    }
}
