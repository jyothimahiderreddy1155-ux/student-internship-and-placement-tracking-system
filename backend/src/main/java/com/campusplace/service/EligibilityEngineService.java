package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.EligibilityStatus;
import com.campusplace.dto.eligibility.EligibilityDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EligibilityEngineService {

    private final EligibilityRuleRepository ruleRepository;
    private final EligibilityEvaluationRepository evaluationRepository;
    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final StudentSkillRepository skillRepository;
    private final CertificationRepository certificationRepository;
    private final ProjectRepository projectRepository;
    private final ResumeRepository resumeRepository;
    private final OpportunityRepository opportunityRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Transactional
    public EligibilityEvaluation evaluateAndPersist(Student student, Opportunity opportunity) {
        EligibilityRule rule = ruleRepository.findByOpportunity_Id(opportunity.getId()).orElse(null);
        Optional<EligibilityEvaluation> existingOpt = evaluationRepository
                .findByOpportunity_IdAndStudent_Id(opportunity.getId(), student.getId());

        if (rule == null) {
            EvaluationDetailsPayload details = EvaluationDetailsPayload.builder()
                    .satisfiedCriteria(List.of("No restrictive eligibility criteria configured"))
                    .failedCriteria(List.of())
                    .missingFields(List.of())
                    .build();
            return saveEvaluation(existingOpt.orElse(null), student, opportunity, EligibilityStatus.ELIGIBLE, 1, details);
        }

        EvaluationOutcome outcome = computeEvaluation(student, rule);

        // Preserve valid officer override if rule version hasn't changed
        if (existingOpt.isPresent() && Boolean.TRUE.equals(existingOpt.get().getIsOverridden())
                && Objects.equals(existingOpt.get().getRuleVersion(), rule.getRuleVersion())) {
            EligibilityEvaluation existing = existingOpt.get();
            existing.setDetailsJson(writeJson(outcome.details));
            existing.setEvaluatedAt(LocalDateTime.now());
            return evaluationRepository.save(existing);
        }

        EligibilityEvaluation saved = saveEvaluation(
                existingOpt.orElse(null),
                student,
                opportunity,
                outcome.status,
                rule.getRuleVersion(),
                outcome.details
        );

        // Reset override if rule version changed
        if (existingOpt.isPresent() && Boolean.TRUE.equals(saved.getIsOverridden())
                && !Objects.equals(saved.getRuleVersion(), rule.getRuleVersion())) {
            saved.setIsOverridden(false);
            saved.setOverrideReason(null);
            saved.setOverriddenBy(null);
            saved = evaluationRepository.save(saved);
        }
        return saved;
    }

    public EvaluationOutcome computeEvaluation(Student student, EligibilityRule rule) {
        List<String> satisfied = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        StudentAcademics academics = academicsRepository.findByStudent_Id(student.getId()).orElse(null);

        // 1. Minimum CGPA
        if (rule.getMinCgpa() != null) {
            if (academics == null || academics.getCgpa() == null) {
                missing.add("cgpa");
            } else if (academics.getCgpa().compareTo(rule.getMinCgpa()) >= 0) {
                satisfied.add(String.format("CGPA %.2f meets minimum %.2f", academics.getCgpa(), rule.getMinCgpa()));
            } else {
                failed.add(String.format("CGPA %.2f is below minimum required %.2f", academics.getCgpa(), rule.getMinCgpa()));
            }
        }

        // 2. Max active backlogs
        if (rule.getMaxActiveBacklogs() != null) {
            if (academics == null || academics.getActiveBacklogs() == null) {
                missing.add("activeBacklogs");
            } else if (academics.getActiveBacklogs() <= rule.getMaxActiveBacklogs()) {
                satisfied.add(String.format("Active backlogs %d within max %d",
                        academics.getActiveBacklogs(), rule.getMaxActiveBacklogs()));
            } else {
                failed.add(String.format("Active backlogs %d exceeds maximum allowed %d",
                        academics.getActiveBacklogs(), rule.getMaxActiveBacklogs()));
            }
        }

        // 3. Max total backlogs
        if (rule.getMaxTotalBacklogs() != null) {
            if (academics == null || academics.getTotalBacklogs() == null) {
                missing.add("totalBacklogs");
            } else if (academics.getTotalBacklogs() <= rule.getMaxTotalBacklogs()) {
                satisfied.add(String.format("Total backlogs %d within max %d",
                        academics.getTotalBacklogs(), rule.getMaxTotalBacklogs()));
            } else {
                failed.add(String.format("Total backlogs %d exceeds maximum allowed %d",
                        academics.getTotalBacklogs(), rule.getMaxTotalBacklogs()));
            }
        }

        // 4. 10th percentage
        if (rule.getMinTenthPercentage() != null) {
            if (academics == null || academics.getTenthPercentage() == null) {
                missing.add("tenthPercentage");
            } else if (academics.getTenthPercentage().compareTo(rule.getMinTenthPercentage()) >= 0) {
                satisfied.add(String.format("10th percentage %.2f%% meets minimum %.2f%%",
                        academics.getTenthPercentage(), rule.getMinTenthPercentage()));
            } else {
                failed.add(String.format("10th percentage %.2f%% is below minimum required %.2f%%",
                        academics.getTenthPercentage(), rule.getMinTenthPercentage()));
            }
        }

        // 5. 12th/Diploma percentage
        if (rule.getMinTwelfthOrDiplomaPercentage() != null) {
            if (academics == null || academics.getTwelfthOrDiplomaPercentage() == null) {
                missing.add("twelfthOrDiplomaPercentage");
            } else if (academics.getTwelfthOrDiplomaPercentage().compareTo(rule.getMinTwelfthOrDiplomaPercentage()) >= 0) {
                satisfied.add(String.format("12th/Diploma percentage %.2f%% meets minimum %.2f%%",
                        academics.getTwelfthOrDiplomaPercentage(), rule.getMinTwelfthOrDiplomaPercentage()));
            } else {
                failed.add(String.format("12th/Diploma percentage %.2f%% is below minimum required %.2f%%",
                        academics.getTwelfthOrDiplomaPercentage(), rule.getMinTwelfthOrDiplomaPercentage()));
            }
        }

        // 6. Allowed branches
        List<String> allowedBranches = readList(rule.getAllowedBranchesJson(), new TypeReference<>() {});
        if (!allowedBranches.isEmpty()) {
            String studentBranch = student.getBranch().getCode();
            boolean match = allowedBranches.stream().anyMatch(b -> b.equalsIgnoreCase(studentBranch));
            if (match) {
                satisfied.add("Branch " + studentBranch + " is in allowed branches " + allowedBranches);
            } else {
                failed.add("Branch " + studentBranch + " is not in allowed branches " + allowedBranches);
            }
        }

        // 7. Allowed graduation years
        List<Integer> allowedYears = readList(rule.getAllowedGraduationYearsJson(), new TypeReference<>() {});
        if (!allowedYears.isEmpty()) {
            Integer gradYear = student.getBatch().getGraduationYear();
            if (allowedYears.contains(gradYear)) {
                satisfied.add("Graduation year " + gradYear + " is eligible " + allowedYears);
            } else {
                failed.add("Graduation year " + gradYear + " is not in eligible cohorts " + allowedYears);
            }
        }

        // 8. Required skills
        List<String> requiredSkills = readList(rule.getRequiredSkillsJson(), new TypeReference<>() {});
        if (!requiredSkills.isEmpty()) {
            List<String> studentSkills = skillRepository.findByStudent_Id(student.getId())
                    .stream().map(s -> s.getSkillName().trim().toLowerCase()).toList();
            for (String reqSkill : requiredSkills) {
                if (studentSkills.contains(reqSkill.trim().toLowerCase())) {
                    satisfied.add("Required skill present: " + reqSkill);
                } else {
                    failed.add("Missing required skill: " + reqSkill);
                }
            }
        }

        // 9. Required certifications
        List<String> requiredCerts = readList(rule.getRequiredCertificationsJson(), new TypeReference<>() {});
        if (!requiredCerts.isEmpty()) {
            List<String> studentCerts = certificationRepository.findByStudent_Id(student.getId())
                    .stream().map(c -> c.getTitle().trim().toLowerCase()).toList();
            for (String reqCert : requiredCerts) {
                boolean hasCert = studentCerts.stream().anyMatch(c -> c.contains(reqCert.trim().toLowerCase()));
                if (hasCert) {
                    satisfied.add("Required certification matched: " + reqCert);
                } else {
                    failed.add("Missing required certification: " + reqCert);
                }
            }
        }

        // 10. Custom conditions
        List<CustomCondition> customConditions = readList(rule.getCustomConditionsJson(), new TypeReference<>() {});
        if (!customConditions.isEmpty()) {
            long resumeCount = resumeRepository.countByStudent_Id(student.getId());
            int projectCount = projectRepository.findByStudent_Id(student.getId()).size();
            int certCount = certificationRepository.findByStudent_Id(student.getId()).size();
            for (CustomCondition cond : customConditions) {
                evaluateCustomCondition(cond, student, academics, resumeCount, projectCount, certCount,
                        satisfied, failed, missing);
            }
        }

        EligibilityStatus status;
        if (!failed.isEmpty()) {
            status = EligibilityStatus.INELIGIBLE;
        } else if (!missing.isEmpty()) {
            status = EligibilityStatus.NEEDS_INFO;
        } else {
            status = EligibilityStatus.ELIGIBLE;
        }

        return new EvaluationOutcome(status, EvaluationDetailsPayload.builder()
                .satisfiedCriteria(satisfied)
                .failedCriteria(failed)
                .missingFields(missing)
                .build());
    }

    private void evaluateCustomCondition(CustomCondition cond, Student student, StudentAcademics academics,
                                         long resumeCount, int projectCount, int certCount,
                                         List<String> satisfied, List<String> failed, List<String> missing) {
        if (cond.getField() == null || cond.getOperator() == null) return;
        String field = cond.getField().trim();
        String op = cond.getOperator().trim().toUpperCase();
        Object expected = cond.getValue();

        switch (field) {
            case "resumeUploaded" -> {
                boolean expectedBool = Boolean.parseBoolean(String.valueOf(expected));
                boolean actual = resumeCount > 0;
                if (actual == expectedBool) {
                    satisfied.add("Resume uploaded requirement satisfied");
                } else {
                    failed.add("A PDF resume must be uploaded before applying");
                }
            }
            case "academicVerified" -> {
                boolean expectedBool = Boolean.parseBoolean(String.valueOf(expected));
                boolean actual = academics != null && Boolean.TRUE.equals(academics.getIsVerified());
                if (actual == expectedBool) {
                    satisfied.add("Academic verification status matches (" + actual + ")");
                } else {
                    failed.add("Academic profile verification required (" + expectedBool + ")");
                }
            }
            case "minProjects" -> compareNumeric(projectCount, expected, op, "Completed projects", satisfied, failed);
            case "minCertifications" -> compareNumeric(certCount, expected, op, "Certifications count", satisfied, failed);
            case "cgpa" -> {
                if (academics == null || academics.getCgpa() == null) {
                    missing.add("cgpa");
                } else {
                    compareNumeric(academics.getCgpa().doubleValue(), expected, op, "CGPA", satisfied, failed);
                }
            }
            case "placementStatus" -> {
                String actual = student.getPlacementStatus().name();
                boolean eq = actual.equalsIgnoreCase(String.valueOf(expected));
                if (("EQUALS".equals(op) && eq) || ("NOT_EQUALS".equals(op) && !eq)) {
                    satisfied.add("Placement status " + actual + " satisfies " + op + " " + expected);
                } else {
                    failed.add("Placement status " + actual + " fails condition " + op + " " + expected);
                }
            }
            default -> log.debug("Ignoring unknown custom eligibility field: {}", field);
        }
    }

    private void compareNumeric(double actual, Object expectedObj, String op, String label,
                                List<String> satisfied, List<String> failed) {
        double expected = Double.parseDouble(String.valueOf(expectedObj));
        boolean pass = switch (op) {
            case "GTE", ">=" -> actual >= expected;
            case "GT", ">" -> actual > expected;
            case "LTE", "<=" -> actual <= expected;
            case "LT", "<" -> actual < expected;
            case "EQUALS", "EQ", "==" -> Double.compare(actual, expected) == 0;
            default -> false;
        };
        if (pass) {
            satisfied.add(String.format("%s (%.2f) satisfies %s %.2f", label, actual, op, expected));
        } else {
            failed.add(String.format("%s (%.2f) does not satisfy %s %.2f", label, actual, op, expected));
        }
    }

    @Transactional
    public void recalculateForStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        List<Opportunity> opportunities = opportunityRepository.findAll();
        for (Opportunity opp : opportunities) {
            evaluateAndPersist(student, opp);
        }
    }

    @Transactional
    public void recalculateForOpportunity(Long opportunityId) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        List<Student> students = studentRepository.findAll();
        for (Student student : students) {
            evaluateAndPersist(student, opp);
        }
    }

    @Transactional
    public EligibilityEvaluationDto overrideEligibility(Long opportunityId, Long studentId, String reason, Long officerUserId) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Override reason is mandatory");
        }
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        EligibilityRule rule = ruleRepository.findByOpportunity_Id(opportunityId).orElse(null);
        if (rule != null && Boolean.FALSE.equals(rule.getAllowOfficerOverride())) {
            throw new BusinessRuleException("Eligibility override is disabled for this opportunity's rule");
        }
        User officer = userRepository.findById(officerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Officer user not found"));

        EligibilityEvaluation eval = evaluateAndPersist(student, opp);
        String beforeStatus = eval.getStatus().name();
        eval.setStatus(EligibilityStatus.ELIGIBLE);
        eval.setIsOverridden(true);
        eval.setOverrideReason(reason.trim());
        eval.setOverriddenBy(officer);
        eval.setEvaluatedAt(LocalDateTime.now());
        eval = evaluationRepository.save(eval);

        auditLogService.log(
                "ELIGIBILITY_OVERRIDDEN",
                "ELIGIBILITY_EVALUATION",
                opp.getId() + ":" + student.getId(),
                "status=" + beforeStatus,
                "status=ELIGIBLE,overridden=true,reason=" + reason.trim()
        );
        notificationService.notifyUser(
                student.getUser(),
                "Eligibility Override Granted",
                "Placement Officer granted an eligibility override for " + opp.getTitle() + " (" + opp.getCompany().getName() + "). Reason: " + reason.trim(),
                "ELIGIBILITY_OVERRIDE",
                "OPPORTUNITY",
                opp.getId()
        );
        return toDto(eval);
    }

    @Transactional
    public EligibilityRuleDto updateRule(Long opportunityId, EligibilityRuleDto dto) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        EligibilityRule rule = ruleRepository.findByOpportunity_Id(opportunityId)
                .orElse(EligibilityRule.builder().opportunity(opp).ruleVersion(0).build());

        rule.setMinCgpa(dto.getMinCgpa());
        rule.setMaxActiveBacklogs(dto.getMaxActiveBacklogs());
        rule.setMaxTotalBacklogs(dto.getMaxTotalBacklogs());
        rule.setMinTenthPercentage(dto.getMinTenthPercentage());
        rule.setMinTwelfthOrDiplomaPercentage(dto.getMinTwelfthOrDiplomaPercentage());
        rule.setAllowedBranchesJson(writeJson(dto.getAllowedBranches() != null ? dto.getAllowedBranches() : List.of()));
        rule.setAllowedGraduationYearsJson(writeJson(dto.getAllowedGraduationYears() != null ? dto.getAllowedGraduationYears() : List.of()));
        rule.setRequiredSkillsJson(writeJson(dto.getRequiredSkills() != null ? dto.getRequiredSkills() : List.of()));
        rule.setRequiredCertificationsJson(writeJson(dto.getRequiredCertifications() != null ? dto.getRequiredCertifications() : List.of()));
        rule.setCustomConditionsJson(writeJson(dto.getCustomConditions() != null ? dto.getCustomConditions() : List.of()));
        rule.setAllowOfficerOverride(dto.getAllowOfficerOverride() == null || dto.getAllowOfficerOverride());
        rule.setRuleVersion((rule.getRuleVersion() == null ? 0 : rule.getRuleVersion()) + 1);
        rule = ruleRepository.save(rule);

        recalculateForOpportunity(opportunityId);
        auditLogService.log("ELIGIBILITY_RULE_UPDATED", "OPPORTUNITY", String.valueOf(opportunityId),
                null, "ruleVersion=" + rule.getRuleVersion());
        return toRuleDto(rule);
    }

    @Transactional(readOnly = true)
    public EligibilityRuleDto getRule(Long opportunityId) {
        EligibilityRule rule = ruleRepository.findByOpportunity_Id(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Eligibility rule not found for opportunity " + opportunityId));
        return toRuleDto(rule);
    }

    @Transactional
    public List<EligibilityEvaluationDto> getOpportunityEvaluations(Long opportunityId) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        List<Student> students = studentRepository.findAll();
        List<EligibilityEvaluationDto> results = new ArrayList<>();
        for (Student student : students) {
            EligibilityEvaluation eval = evaluationRepository
                    .findByOpportunity_IdAndStudent_Id(opportunityId, student.getId())
                    .orElseGet(() -> evaluateAndPersist(student, opp));
            results.add(toDto(eval));
        }
        return results;
    }

    @Transactional
    public EligibilityEvaluationDto evaluateForStudentAndOpportunity(Long studentId, Long opportunityId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        EligibilityEvaluation eval = evaluationRepository.findByOpportunity_IdAndStudent_Id(opportunityId, studentId)
                .orElseGet(() -> evaluateAndPersist(student, opp));
        return toDto(eval);
    }

    public EligibilityRuleDto toRuleDto(EligibilityRule rule) {
        return EligibilityRuleDto.builder()
                .minCgpa(rule.getMinCgpa())
                .maxActiveBacklogs(rule.getMaxActiveBacklogs())
                .maxTotalBacklogs(rule.getMaxTotalBacklogs())
                .minTenthPercentage(rule.getMinTenthPercentage())
                .minTwelfthOrDiplomaPercentage(rule.getMinTwelfthOrDiplomaPercentage())
                .allowedBranches(readList(rule.getAllowedBranchesJson(), new TypeReference<>() {}))
                .allowedGraduationYears(readList(rule.getAllowedGraduationYearsJson(), new TypeReference<>() {}))
                .requiredSkills(readList(rule.getRequiredSkillsJson(), new TypeReference<>() {}))
                .requiredCertifications(readList(rule.getRequiredCertificationsJson(), new TypeReference<>() {}))
                .customConditions(readList(rule.getCustomConditionsJson(), new TypeReference<>() {}))
                .allowOfficerOverride(rule.getAllowOfficerOverride())
                .ruleVersion(rule.getRuleVersion())
                .build();
    }

    public EligibilityEvaluationDto toDto(EligibilityEvaluation eval) {
        Student s = eval.getStudent();
        BigDecimal cgpa = academicsRepository.findByStudent_Id(s.getId()).map(StudentAcademics::getCgpa).orElse(null);
        EvaluationDetailsPayload details = parseDetails(eval.getDetailsJson());
        return EligibilityEvaluationDto.builder()
                .id(eval.getId())
                .opportunityId(eval.getOpportunity().getId())
                .opportunityTitle(eval.getOpportunity().getTitle())
                .studentId(s.getId())
                .studentName(s.getUser().getFullName())
                .rollNumber(s.getRollNumber())
                .branchCode(s.getBranch().getCode())
                .graduationYear(s.getBatch().getGraduationYear())
                .cgpa(cgpa)
                .status(eval.getStatus())
                .isOverridden(eval.getIsOverridden())
                .overrideReason(eval.getOverrideReason())
                .overriddenByName(eval.getOverriddenBy() != null ? eval.getOverriddenBy().getFullName() : null)
                .ruleVersion(eval.getRuleVersion())
                .evaluatedAt(eval.getEvaluatedAt())
                .satisfiedCriteria(details.getSatisfiedCriteria())
                .failedCriteria(details.getFailedCriteria())
                .missingFields(details.getMissingFields())
                .build();
    }

    private EligibilityEvaluation saveEvaluation(EligibilityEvaluation existing, Student student, Opportunity opp,
                                               EligibilityStatus status, int ruleVersion, EvaluationDetailsPayload details) {
        EligibilityEvaluation eval = existing != null ? existing : new EligibilityEvaluation();
        eval.setStudent(student);
        eval.setOpportunity(opp);
        eval.setStatus(status);
        eval.setRuleVersion(ruleVersion);
        eval.setDetailsJson(writeJson(details));
        eval.setEvaluatedAt(LocalDateTime.now());
        if (eval.getIsOverridden() == null) eval.setIsOverridden(false);
        return evaluationRepository.save(eval);
    }

    private EvaluationDetailsPayload parseDetails(String json) {
        if (json == null || json.isBlank()) {
            return EvaluationDetailsPayload.builder()
                    .satisfiedCriteria(List.of()).failedCriteria(List.of()).missingFields(List.of()).build();
        }
        try {
            return objectMapper.readValue(json, EvaluationDetailsPayload.class);
        } catch (Exception e) {
            return EvaluationDetailsPayload.builder()
                    .satisfiedCriteria(List.of()).failedCriteria(List.of()).missingFields(List.of()).build();
        }
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    public record EvaluationOutcome(EligibilityStatus status, EvaluationDetailsPayload details) {}
}
