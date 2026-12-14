package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.*;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final ResumeRepository resumeRepository;
    private final CompanyRepository companyRepository;
    private final OpportunityRepository opportunityRepository;
    private final EligibilityEvaluationRepository evaluationRepository;
    private final ApplicationRepository applicationRepository;
    private final InterviewScheduleRepository interviewScheduleRepository;
    private final RecruiterRepository recruiterRepository;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BranchPlacementStat {
        private String branchCode;
        private String branchName;
        private long totalStudents;
        private long placedStudents;
        private double placementRatePercent;
        private String estimateNote;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CompanyRecruitmentStat {
        private String companyName;
        private long opportunitiesCount;
        private long applicationsCount;
        private long shortlistedCount;
        private long selectedCount;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StatusCountStat {
        private String status;
        private long count;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DataQualityIssue {
        private Long studentId;
        private String rollNumber;
        private String studentName;
        private String branchCode;
        private List<String> issues;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DashboardSummary {
        private long totalStudents;
        private long totalCompanies;
        private long verifiedCompanies;
        private long activeUsers;
        private long totalOpportunities;
        private long openPlacementDrives;
        private long openInternships;
        private long totalApplications;
        private long shortlistedCount;
        private long selectedCount;
        private long placedStudents;
        private long upcomingInterviews;
        private long eligibleOpportunitiesCount;
        private long ineligibleOpportunitiesCount;
        private long needsInfoOpportunitiesCount;
        private BigDecimal averageCtcLpa;
        private BigDecimal highestCtcLpa;
        private double overallPlacementPercent;
        private String historicalEstimateDisclaimer;
        private List<BranchPlacementStat> branchStats;
        private List<CompanyRecruitmentStat> companyStats;
        private List<StatusCountStat> applicationFunnel;
    }

    @Transactional(readOnly = true)
    public DashboardSummary getDashboardSummary(UserPrincipal actor) {
        List<Student> allStudents = studentRepository.findAll();
        List<Opportunity> allOpps = opportunityRepository.findAll();
        List<Application> allApps = applicationRepository.findAll();

        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId()).orElse(null);
            if (r != null) {
                Long cid = r.getCompany().getId();
                allOpps = opportunityRepository.findByCompany_IdOrderByCreatedAtDesc(cid);
                allApps = applicationRepository.findByOpportunity_Company_IdOrderByAppliedAtDesc(cid);
            }
        }

        long placedCount = allStudents.stream()
                .filter(s -> s.getPlacementStatus() == PlacementStatus.PLACED)
                .count();
        long openDrives = allOpps.stream()
                .filter(o -> o.getOpportunityType() == OpportunityType.FULL_TIME
                        && (o.getStatus() == OpportunityStatus.APPLICATIONS_OPEN || o.getStatus() == OpportunityStatus.PUBLISHED))
                .count();
        long openInternships = allOpps.stream()
                .filter(o -> o.getOpportunityType() == OpportunityType.INTERNSHIP
                        && (o.getStatus() == OpportunityStatus.APPLICATIONS_OPEN || o.getStatus() == OpportunityStatus.PUBLISHED))
                .count();

        long shortlisted = allApps.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SHORTLISTED
                        || a.getStatus() == ApplicationStatus.ASSESSMENT
                        || a.getStatus() == ApplicationStatus.INTERVIEW)
                .count();
        long selected = allApps.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SELECTED || a.getStatus() == ApplicationStatus.OFFER_ACCEPTED)
                .count();

        long upcomingInterviews = interviewScheduleRepository.countByStatusInAndStartTimeAfter(
                List.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED), LocalDateTime.now());

        // Verified LPA CTC stats from placed students
        List<BigDecimal> placedCtcLpa = allStudents.stream()
                .filter(s -> s.getPlacementStatus() == PlacementStatus.PLACED && s.getPlacedOpportunity() != null)
                .map(Student::getPlacedOpportunity)
                .filter(o -> o.getCompensationAmount() != null && o.getCompensationUnit() == CompensationUnit.LPA)
                .map(Opportunity::getCompensationAmount)
                .toList();

        BigDecimal avgCtc = BigDecimal.ZERO;
        BigDecimal maxCtc = BigDecimal.ZERO;
        if (!placedCtcLpa.isEmpty()) {
            BigDecimal sum = placedCtcLpa.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            avgCtc = sum.divide(BigDecimal.valueOf(placedCtcLpa.size()), 2, RoundingMode.HALF_UP);
            maxCtc = placedCtcLpa.stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        }

        double overallPct = allStudents.isEmpty() ? 0.0
                : Math.round((placedCount * 1000.0) / allStudents.size()) / 10.0;

        // Branch-wise stats + historical estimate
        Map<String, List<Student>> byBranch = new LinkedHashMap<>();
        for (Student s : allStudents) {
            byBranch.computeIfAbsent(s.getBranch().getCode(), k -> new ArrayList<>()).add(s);
        }
        List<BranchPlacementStat> branchStats = byBranch.entrySet().stream().map(e -> {
            List<Student> list = e.getValue();
            long placed = list.stream().filter(s -> s.getPlacementStatus() == PlacementStatus.PLACED).count();
            double pct = list.isEmpty() ? 0.0 : Math.round((placed * 1000.0) / list.size()) / 10.0;
            return BranchPlacementStat.builder()
                    .branchCode(e.getKey())
                    .branchName(list.get(0).getBranch().getName())
                    .totalStudents(list.size())
                    .placedStudents(placed)
                    .placementRatePercent(pct)
                    .estimateNote("Historical estimate based on recorded placements (" + placed + "/" + list.size() + ")")
                    .build();
        }).toList();

        // Company stats
        Map<Long, List<Opportunity>> oppsByCompany = new LinkedHashMap<>();
        for (Opportunity o : allOpps) {
            oppsByCompany.computeIfAbsent(o.getCompany().getId(), k -> new ArrayList<>()).add(o);
        }
        List<CompanyRecruitmentStat> companyStats = new ArrayList<>();
        for (Map.Entry<Long, List<Opportunity>> e : oppsByCompany.entrySet()) {
            String cname = e.getValue().get(0).getCompany().getName();
            Set<Long> oppIds = new HashSet<>();
            e.getValue().forEach(o -> oppIds.add(o.getId()));
            List<Application> compApps = allApps.stream().filter(a -> oppIds.contains(a.getOpportunity().getId())).toList();
            long compShortlisted = compApps.stream().filter(a ->
                    a.getStatus() == ApplicationStatus.SHORTLISTED || a.getStatus() == ApplicationStatus.INTERVIEW).count();
            long compSelected = compApps.stream().filter(a ->
                    a.getStatus() == ApplicationStatus.SELECTED || a.getStatus() == ApplicationStatus.OFFER_ACCEPTED).count();
            companyStats.add(CompanyRecruitmentStat.builder()
                    .companyName(cname)
                    .opportunitiesCount(e.getValue().size())
                    .applicationsCount(compApps.size())
                    .shortlistedCount(compShortlisted)
                    .selectedCount(compSelected)
                    .build());
        }

        // Application funnel
        Map<ApplicationStatus, Long> countsByStatus = new EnumMap<>(ApplicationStatus.class);
        for (Application a : allApps) {
            countsByStatus.merge(a.getStatus(), 1L, Long::sum);
        }
        List<StatusCountStat> funnel = countsByStatus.entrySet().stream()
                .map(e -> StatusCountStat.builder().status(e.getKey().name()).count(e.getValue()).build())
                .toList();

        long eligCount = 0;
        long ineligCount = 0;
        long needsInfoCount = 0;
        if (actor.getRole() == RoleName.STUDENT) {
            Student me = studentRepository.findByUser_Id(actor.getId()).orElse(null);
            if (me != null) {
                List<EligibilityEvaluation> myEvals = evaluationRepository.findByStudent_Id(me.getId());
                eligCount = myEvals.stream().filter(e -> e.getStatus() == EligibilityStatus.ELIGIBLE).count();
                ineligCount = myEvals.stream().filter(e -> e.getStatus() == EligibilityStatus.INELIGIBLE).count();
                needsInfoCount = myEvals.stream().filter(e -> e.getStatus() == EligibilityStatus.NEEDS_INFO).count();
                allApps = applicationRepository.findByStudent_IdOrderByAppliedAtDesc(me.getId());
                shortlisted = allApps.stream().filter(a ->
                        a.getStatus() == ApplicationStatus.SHORTLISTED || a.getStatus() == ApplicationStatus.INTERVIEW).count();
                selected = allApps.stream().filter(a ->
                        a.getStatus() == ApplicationStatus.SELECTED || a.getStatus() == ApplicationStatus.OFFER_ACCEPTED).count();
            }
        }

        return DashboardSummary.builder()
                .totalStudents(allStudents.size())
                .totalCompanies(companyRepository.count())
                .verifiedCompanies(companyRepository.findByVerificationStatus(CompanyVerificationStatus.VERIFIED).size())
                .activeUsers(userRepository.countByIsActiveTrue())
                .totalOpportunities(allOpps.size())
                .openPlacementDrives(openDrives)
                .openInternships(openInternships)
                .totalApplications(allApps.size())
                .shortlistedCount(shortlisted)
                .selectedCount(selected)
                .placedStudents(placedCount)
                .upcomingInterviews(upcomingInterviews)
                .eligibleOpportunitiesCount(eligCount)
                .ineligibleOpportunitiesCount(ineligCount)
                .needsInfoOpportunitiesCount(needsInfoCount)
                .averageCtcLpa(avgCtc)
                .highestCtcLpa(maxCtc)
                .overallPlacementPercent(overallPct)
                .historicalEstimateDisclaimer("Branch placement rates are estimates derived strictly from recorded historical student placement records.")
                .branchStats(branchStats)
                .companyStats(companyStats)
                .applicationFunnel(funnel)
                .build();
    }

    @Transactional(readOnly = true)
    public List<DataQualityIssue> runDataQualityChecks() {
        List<DataQualityIssue> report = new ArrayList<>();
        for (Student s : studentRepository.findAll()) {
            List<String> issues = new ArrayList<>();
            StudentAcademics acad = academicsRepository.findByStudent_Id(s.getId()).orElse(null);
            if (acad == null) {
                issues.add("Missing academic record");
            } else {
                if (acad.getCgpa() == null) issues.add("Missing CGPA");
                if (acad.getTenthPercentage() == null) issues.add("Missing 10th percentage");
                if (acad.getTwelfthOrDiplomaPercentage() == null) issues.add("Missing 12th/Diploma percentage");
                if (acad.getActiveBacklogs() == null) issues.add("Missing active backlog count");
                if (!Boolean.TRUE.equals(acad.getIsVerified())) issues.add("Academics pending officer verification");
            }
            if (resumeRepository.countByStudent_Id(s.getId()) == 0) {
                issues.add("No PDF resume uploaded");
            }
            if (!issues.isEmpty()) {
                report.add(DataQualityIssue.builder()
                        .studentId(s.getId())
                        .rollNumber(s.getRollNumber())
                        .studentName(s.getUser().getFullName())
                        .branchCode(s.getBranch().getCode())
                        .issues(issues)
                        .build());
            }
        }
        return report;
    }
}
