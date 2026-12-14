package com.campusplace.service;

import com.campusplace.domain.entity.Application;
import com.campusplace.domain.entity.Student;
import com.campusplace.domain.entity.StudentAcademics;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityEvaluationDto;
import com.campusplace.repository.ApplicationRepository;
import com.campusplace.repository.StudentAcademicsRepository;
import com.campusplace.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final ApplicationRepository applicationRepository;
    private final EligibilityEngineService eligibilityEngineService;

    @Transactional(readOnly = true)
    public String exportPlacementOutcomesCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Roll Number,Student Name,Email,Branch,Graduation Year,CGPA,Active Backlogs,Verified,Placement Status,Placed Company,Placed Role\n");
        for (Student s : studentRepository.findAll()) {
            StudentAcademics acad = academicsRepository.findByStudent_Id(s.getId()).orElse(null);
            sb.append(csv(s.getRollNumber())).append(',')
              .append(csv(s.getUser().getFullName())).append(',')
              .append(csv(s.getUser().getEmail())).append(',')
              .append(csv(s.getBranch().getCode())).append(',')
              .append(s.getBatch().getGraduationYear()).append(',')
              .append(acad != null && acad.getCgpa() != null ? acad.getCgpa() : "").append(',')
              .append(acad != null && acad.getActiveBacklogs() != null ? acad.getActiveBacklogs() : "").append(',')
              .append(acad != null && Boolean.TRUE.equals(acad.getIsVerified()) ? "YES" : "NO").append(',')
              .append(s.getPlacementStatus()).append(',')
              .append(csv(s.getPlacedOpportunity() != null ? s.getPlacedOpportunity().getCompany().getName() : "")).append(',')
              .append(csv(s.getPlacedOpportunity() != null ? s.getPlacedOpportunity().getTitle() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportApplicationsCsv(Long opportunityId) {
        List<Application> apps = opportunityId != null
                ? applicationRepository.findByOpportunity_IdOrderByAppliedAtDesc(opportunityId)
                : applicationRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Application ID,Opportunity,Company,Roll Number,Student Name,Branch,Status,Applied At\n");
        for (Application a : apps) {
            sb.append(a.getId()).append(',')
              .append(csv(a.getOpportunity().getTitle())).append(',')
              .append(csv(a.getOpportunity().getCompany().getName())).append(',')
              .append(csv(a.getStudent().getRollNumber())).append(',')
              .append(csv(a.getStudent().getUser().getFullName())).append(',')
              .append(csv(a.getStudent().getBranch().getCode())).append(',')
              .append(a.getStatus()).append(',')
              .append(a.getAppliedAt())
              .append('\n');
        }
        return sb.toString();
    }

    @Transactional
    public String exportOpportunityEligibilityCsv(Long opportunityId) {
        List<EligibilityEvaluationDto> evals = eligibilityEngineService.getOpportunityEvaluations(opportunityId);
        StringBuilder sb = new StringBuilder();
        sb.append("Roll Number,Student Name,Branch,Graduation Year,CGPA,Eligibility Status,Overridden,Override Reason,Failed Criteria,Missing Fields\n");
        for (EligibilityEvaluationDto e : evals) {
            sb.append(csv(e.getRollNumber())).append(',')
              .append(csv(e.getStudentName())).append(',')
              .append(csv(e.getBranchCode())).append(',')
              .append(e.getGraduationYear()).append(',')
              .append(e.getCgpa() != null ? e.getCgpa() : "").append(',')
              .append(e.getStatus()).append(',')
              .append(Boolean.TRUE.equals(e.getIsOverridden()) ? "YES" : "NO").append(',')
              .append(csv(e.getOverrideReason())).append(',')
              .append(csv(e.getFailedCriteria() != null ? String.join("; ", e.getFailedCriteria()) : "")).append(',')
              .append(csv(e.getMissingFields() != null ? String.join("; ", e.getMissingFields()) : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private String csv(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}
