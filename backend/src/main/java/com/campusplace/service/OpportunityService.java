package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import com.campusplace.domain.enums.OpportunityStatus;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityEvaluationDto;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityRuleDto;
import com.campusplace.dto.opportunity.OpportunityDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class OpportunityService {

    private final OpportunityRepository opportunityRepository;
    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository skillRepository;
    private final ApplicationRepository applicationRepository;
    private final EligibilityRuleRepository ruleRepository;
    private final RecruitmentRoundRepository roundRepository;
    private final EligibilityEngineService eligibilityEngineService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    private static final Map<OpportunityStatus, Set<OpportunityStatus>> ALLOWED_TRANSITIONS = Map.of(
            OpportunityStatus.DRAFT, Set.of(OpportunityStatus.PENDING_APPROVAL, OpportunityStatus.PUBLISHED, OpportunityStatus.APPLICATIONS_OPEN, OpportunityStatus.CANCELLED),
            OpportunityStatus.PENDING_APPROVAL, Set.of(OpportunityStatus.PUBLISHED, OpportunityStatus.APPLICATIONS_OPEN, OpportunityStatus.DRAFT, OpportunityStatus.CANCELLED),
            OpportunityStatus.PUBLISHED, Set.of(OpportunityStatus.APPLICATIONS_OPEN, OpportunityStatus.APPLICATIONS_CLOSED, OpportunityStatus.CANCELLED),
            OpportunityStatus.APPLICATIONS_OPEN, Set.of(OpportunityStatus.APPLICATIONS_CLOSED, OpportunityStatus.IN_PROGRESS, OpportunityStatus.CANCELLED),
            OpportunityStatus.APPLICATIONS_CLOSED, Set.of(OpportunityStatus.IN_PROGRESS, OpportunityStatus.APPLICATIONS_OPEN, OpportunityStatus.COMPLETED, OpportunityStatus.CANCELLED),
            OpportunityStatus.IN_PROGRESS, Set.of(OpportunityStatus.COMPLETED, OpportunityStatus.CANCELLED),
            OpportunityStatus.COMPLETED, Set.of(),
            OpportunityStatus.CANCELLED, Set.of()
    );

    @Transactional
    public OpportunityResponse create(CreateOrUpdateOpportunityRequest req, UserPrincipal actor) {
        User creator = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Company company;
        OpportunityStatus initialStatus;
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            company = recruiter.getCompany();
            initialStatus = req.isSubmitForApproval() ? OpportunityStatus.PENDING_APPROVAL : OpportunityStatus.DRAFT;
        } else {
            if (req.getCompanyId() == null) {
                throw new BusinessRuleException("companyId is required");
            }
            company = companyRepository.findById(req.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
            initialStatus = req.isSubmitForApproval() ? OpportunityStatus.APPLICATIONS_OPEN : OpportunityStatus.DRAFT;
            if (initialStatus == OpportunityStatus.APPLICATIONS_OPEN
                    && company.getVerificationStatus() != CompanyVerificationStatus.VERIFIED) {
                throw new BusinessRuleException("Cannot open applications for an unverified company");
            }
        }

        validateDates(req.getApplicationOpenAt(), req.getApplicationCloseAt());

        Opportunity opp = opportunityRepository.save(Opportunity.builder()
                .company(company)
                .createdBy(creator)
                .title(req.getTitle().trim())
                .opportunityType(req.getOpportunityType())
                .description(req.getDescription())
                .compensationAmount(req.getCompensationAmount())
                .compensationUnit(req.getCompensationUnit())
                .location(req.getLocation())
                .workMode(req.getWorkMode())
                .vacancies(req.getVacancies())
                .applicationOpenAt(req.getApplicationOpenAt())
                .applicationCloseAt(req.getApplicationCloseAt())
                .status(initialStatus)
                .approvedBy(initialStatus == OpportunityStatus.APPLICATIONS_OPEN ? creator : null)
                .build());

        if (req.getEligibilityRule() != null) {
            eligibilityEngineService.updateRule(opp.getId(), req.getEligibilityRule());
        } else {
            eligibilityEngineService.updateRule(opp.getId(), EligibilityRuleDto.builder().allowOfficerOverride(true).build());
        }

        if (req.getRounds() != null) {
            saveRounds(opp, req.getRounds());
        }

        auditLogService.log("OPPORTUNITY_CREATED", "OPPORTUNITY", String.valueOf(opp.getId()), null,
                "title=" + opp.getTitle() + ",status=" + opp.getStatus());

        if (initialStatus == OpportunityStatus.PENDING_APPROVAL) {
            notificationService.notifyRole(RoleName.PLACEMENT_OFFICER,
                    "New Drive Pending Approval",
                    company.getName() + " submitted '" + opp.getTitle() + "' for approval.",
                    "OPPORTUNITY_PENDING", "OPPORTUNITY", opp.getId());
        } else if (initialStatus == OpportunityStatus.APPLICATIONS_OPEN) {
            notificationService.notifyRole(RoleName.STUDENT,
                    "New Opportunity Open: " + opp.getTitle(),
                    company.getName() + " opened applications for " + opp.getTitle() + ".",
                    "OPPORTUNITY_OPEN", "OPPORTUNITY", opp.getId());
        }

        return toResponse(opp, actor);
    }

    @Transactional
    public OpportunityResponse update(Long id, CreateOrUpdateOpportunityRequest req, UserPrincipal actor) {
        Opportunity opp = opportunityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        enforceEditAccess(opp, actor);
        validateDates(req.getApplicationOpenAt(), req.getApplicationCloseAt());

        opp.setTitle(req.getTitle().trim());
        opp.setOpportunityType(req.getOpportunityType());
        opp.setDescription(req.getDescription());
        opp.setCompensationAmount(req.getCompensationAmount());
        opp.setCompensationUnit(req.getCompensationUnit());
        opp.setLocation(req.getLocation());
        opp.setWorkMode(req.getWorkMode());
        opp.setVacancies(req.getVacancies());
        opp.setApplicationOpenAt(req.getApplicationOpenAt());
        opp.setApplicationCloseAt(req.getApplicationCloseAt());
        if (req.isSubmitForApproval() && opp.getStatus() == OpportunityStatus.DRAFT) {
            opp.setStatus(OpportunityStatus.PENDING_APPROVAL);
        }
        opp = opportunityRepository.save(opp);

        if (req.getEligibilityRule() != null) {
            eligibilityEngineService.updateRule(opp.getId(), req.getEligibilityRule());
        }
        if (req.getRounds() != null) {
            List<RecruitmentRound> existing = roundRepository.findByOpportunity_IdOrderByRoundNumberAsc(opp.getId());
            roundRepository.deleteAll(existing);
            saveRounds(opp, req.getRounds());
        }

        auditLogService.log("OPPORTUNITY_UPDATED", "OPPORTUNITY", String.valueOf(opp.getId()), null,
                "title=" + opp.getTitle());
        return toResponse(opp, actor);
    }

    @Transactional
    public OpportunityResponse transitionStatus(Long id, OpportunityTransitionRequest req, UserPrincipal actor) {
        Opportunity opp = opportunityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));

        OpportunityStatus current = opp.getStatus();
        OpportunityStatus target = req.getTargetStatus();

        if (!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(target)) {
            throw new BusinessRuleException("Invalid opportunity status transition from " + current + " to " + target);
        }

        if (actor.getRole() == RoleName.RECRUITER) {
            enforceEditAccess(opp, actor);
            if (!(current == OpportunityStatus.DRAFT && target == OpportunityStatus.PENDING_APPROVAL)) {
                throw new ForbiddenException("Recruiters can only submit DRAFT opportunities for approval");
            }
        }

        if ((target == OpportunityStatus.PUBLISHED || target == OpportunityStatus.APPLICATIONS_OPEN)
                && opp.getCompany().getVerificationStatus() != CompanyVerificationStatus.VERIFIED) {
            throw new BusinessRuleException("Company must be VERIFIED before publishing or opening an opportunity");
        }

        if (target == OpportunityStatus.CANCELLED && (req.getReason() == null || req.getReason().isBlank())) {
            throw new BusinessRuleException("Cancellation reason is required");
        }

        opp.setStatus(target);
        if (target == OpportunityStatus.CANCELLED) {
            opp.setCancellationReason(req.getReason().trim());
        }
        if (target == OpportunityStatus.PUBLISHED || target == OpportunityStatus.APPLICATIONS_OPEN) {
            User officer = userRepository.findById(actor.getId()).orElse(null);
            opp.setApprovedBy(officer);
        }
        opp = opportunityRepository.save(opp);

        if (target == OpportunityStatus.PUBLISHED || target == OpportunityStatus.APPLICATIONS_OPEN) {
            eligibilityEngineService.recalculateForOpportunity(opp.getId());
            notificationService.notifyRole(RoleName.STUDENT,
                    "New Opportunity: " + opp.getTitle(),
                    opp.getCompany().getName() + " is now hiring for " + opp.getTitle() + ".",
                    "OPPORTUNITY_OPEN", "OPPORTUNITY", opp.getId());
        }

        auditLogService.log("OPPORTUNITY_STATUS_CHANGED", "OPPORTUNITY", String.valueOf(opp.getId()),
                "status=" + current, "status=" + target);
        return toResponse(opp, actor);
    }

    @Transactional
    public List<OpportunityResponse> listForUser(UserPrincipal actor) {
        List<Opportunity> opportunities;
        if (actor.getRole() == RoleName.STUDENT) {
            opportunities = opportunityRepository.findByStatusInOrderByCreatedAtDesc(List.of(
                    OpportunityStatus.PUBLISHED,
                    OpportunityStatus.APPLICATIONS_OPEN,
                    OpportunityStatus.APPLICATIONS_CLOSED,
                    OpportunityStatus.IN_PROGRESS,
                    OpportunityStatus.COMPLETED
            ));
        } else if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            opportunities = opportunityRepository.findByCompany_IdOrderByCreatedAtDesc(recruiter.getCompany().getId());
        } else {
            opportunities = opportunityRepository.findAllByOrderByCreatedAtDesc();
        }
        return opportunities.stream().map(o -> toResponse(o, actor)).toList();
    }

    @Transactional
    public OpportunityResponse getById(Long id, UserPrincipal actor) {
        Opportunity opp = opportunityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        if (actor.getRole() == RoleName.RECRUITER) {
            enforceEditAccess(opp, actor);
        }
        return toResponse(opp, actor);
    }

    public OpportunityResponse toResponse(Opportunity opp, UserPrincipal actor) {
        EligibilityRuleDto ruleDto = ruleRepository.findByOpportunity_Id(opp.getId())
                .map(eligibilityEngineService::toRuleDto)
                .orElse(null);

        List<RoundDto> rounds = roundRepository.findByOpportunity_IdOrderByRoundNumberAsc(opp.getId())
                .stream()
                .map(r -> {
                    RoundDto d = new RoundDto();
                    d.setId(r.getId());
                    d.setRoundNumber(r.getRoundNumber());
                    d.setName(r.getName());
                    d.setRoundType(r.getRoundType());
                    d.setScheduledDate(r.getScheduledDate());
                    d.setNotes(r.getNotes());
                    return d;
                }).toList();

        EligibilityEvaluationDto myEval = null;
        Boolean alreadyApplied = null;
        SkillGapSummary skillGap = null;
        if (actor.getRole() == RoleName.STUDENT) {
            Student student = studentRepository.findByUser_Id(actor.getId()).orElse(null);
            if (student != null) {
                myEval = eligibilityEngineService.evaluateForStudentAndOpportunity(student.getId(), opp.getId());
                alreadyApplied = applicationRepository.existsByOpportunity_IdAndStudent_Id(opp.getId(), student.getId());
                skillGap = computeSkillGap(student, ruleDto);
            }
        }

        return OpportunityResponse.builder()
                .id(opp.getId())
                .companyId(opp.getCompany().getId())
                .companyName(opp.getCompany().getName())
                .companyVerificationStatus(opp.getCompany().getVerificationStatus())
                .title(opp.getTitle())
                .opportunityType(opp.getOpportunityType())
                .description(opp.getDescription())
                .compensationAmount(opp.getCompensationAmount())
                .compensationUnit(opp.getCompensationUnit())
                .location(opp.getLocation())
                .workMode(opp.getWorkMode())
                .vacancies(opp.getVacancies())
                .applicationOpenAt(opp.getApplicationOpenAt())
                .applicationCloseAt(opp.getApplicationCloseAt())
                .status(opp.getStatus())
                .cancellationReason(opp.getCancellationReason())
                .createdAt(opp.getCreatedAt())
                .eligibilityRule(ruleDto)
                .rounds(rounds)
                .myEligibility(myEval)
                .applicationCount(applicationRepository.countByOpportunity_Id(opp.getId()))
                .alreadyApplied(alreadyApplied)
                .skillGap(skillGap)
                .build();
    }

    private SkillGapSummary computeSkillGap(Student student, EligibilityRuleDto rule) {
        List<String> reqSkills = (rule != null && rule.getRequiredSkills() != null) ? rule.getRequiredSkills() : List.of();
        if (reqSkills.isEmpty()) {
            return SkillGapSummary.builder()
                    .totalRequiredSkills(0)
                    .matchedSkillsCount(0)
                    .matchedSkills(List.of())
                    .missingSkills(List.of())
                    .readinessPercent(100)
                    .note("Readiness indicator only (no specific required skills listed; not a placement guarantee).")
                    .build();
        }
        Set<String> studentSkills = new HashSet<>();
        skillRepository.findByStudent_Id(student.getId())
                .forEach(s -> studentSkills.add(s.getSkillName().trim().toLowerCase()));
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String req : reqSkills) {
            if (studentSkills.contains(req.trim().toLowerCase())) {
                matched.add(req);
            } else {
                missing.add(req);
            }
        }
        int pct = (int) Math.round((matched.size() * 100.0) / reqSkills.size());
        return SkillGapSummary.builder()
                .totalRequiredSkills(reqSkills.size())
                .matchedSkillsCount(matched.size())
                .matchedSkills(matched)
                .missingSkills(missing)
                .readinessPercent(pct)
                .note("Guidance/readiness indicator based on required skills (not a placement guarantee).")
                .build();
    }

    private void saveRounds(Opportunity opp, List<RoundDto> rounds) {
        for (RoundDto dto : rounds) {
            roundRepository.save(RecruitmentRound.builder()
                    .opportunity(opp)
                    .roundNumber(dto.getRoundNumber())
                    .name(dto.getName().trim())
                    .roundType(dto.getRoundType())
                    .scheduledDate(dto.getScheduledDate())
                    .notes(dto.getNotes())
                    .build());
        }
    }

    private void validateDates(java.time.LocalDateTime open, java.time.LocalDateTime close) {
        if (open != null && close != null && !close.isAfter(open)) {
            throw new BusinessRuleException("Application close date must be after open date");
        }
    }

    private void enforceEditAccess(Opportunity opp, UserPrincipal actor) {
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!r.getCompany().getId().equals(opp.getCompany().getId())) {
                throw new ForbiddenException("Cannot access another company's opportunity");
            }
        }
    }
}
