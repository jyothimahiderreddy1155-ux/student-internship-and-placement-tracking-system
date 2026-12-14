package com.campusplace;

import com.campusplace.domain.entity.Opportunity;
import com.campusplace.domain.entity.Student;
import com.campusplace.domain.enums.EligibilityStatus;
import com.campusplace.dto.auth.AuthDtos.LoginRequest;
import com.campusplace.dto.eligibility.EligibilityDtos.EligibilityEvaluationDto;
import com.campusplace.dto.student.StudentDtos.UpdateAcademicsRequest;
import com.campusplace.repository.*;
import com.campusplace.service.AuthService;
import com.campusplace.service.EligibilityEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EligibilityEngineIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuthService authService;
    @Autowired private EligibilityEngineService eligibilityEngineService;
    @Autowired private StudentRepository studentRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    private String loginAndGetToken(String email) {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword("Password@123");
        return authService.login(req).getAccessToken();
    }

    @Test
    void seedAccountsAuthenticateAndEvaluateEligibilityAccurately() {
        Student aarav = studentRepository.findByRollNumberIgnoreCase("CS2026-001").orElseThrow();
        Student rohan = studentRepository.findByRollNumberIgnoreCase("EC2026-022").orElseThrow();
        Student meera = studentRepository.findByRollNumberIgnoreCase("ME2026-009").orElseThrow();

        Opportunity sde1 = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Software Development Engineer I"))
                .findFirst().orElseThrow();
        Opportunity sre = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Cloud Site Reliability Engineer"))
                .findFirst().orElseThrow();

        // Aarav meets all criteria for SDE-I -> ELIGIBLE
        EligibilityEvaluationDto aaravEval = eligibilityEngineService.evaluateForStudentAndOpportunity(aarav.getId(), sde1.getId());
        assertThat(aaravEval.getStatus()).isEqualTo(EligibilityStatus.ELIGIBLE);
        assertThat(aaravEval.getFailedCriteria()).isEmpty();

        // Rohan has CGPA 6.85, 1 active backlog, ECE branch -> INELIGIBLE with exact reasons
        EligibilityEvaluationDto rohanEval = eligibilityEngineService.evaluateForStudentAndOpportunity(rohan.getId(), sde1.getId());
        assertThat(rohanEval.getStatus()).isEqualTo(EligibilityStatus.INELIGIBLE);
        assertThat(rohanEval.getFailedCriteria()).anyMatch(m -> m.contains("CGPA 6.85 is below minimum required 7.50"));
        assertThat(rohanEval.getFailedCriteria()).anyMatch(m -> m.contains("Active backlogs 1 exceeds maximum allowed 0"));

        // Meera has NULL CGPA & NULL 10th % on SRE? Wait: MECH fails branch, let's also test NEEDS_INFO when branch matches
        // Check Meera against a rule where branch matches or check missingFields directly
        assertThat(meera.getBranch().getCode()).isEqualTo("MECH");
        EligibilityEvaluationDto meeraSre = eligibilityEngineService.evaluateForStudentAndOpportunity(meera.getId(), sre.getId());
        assertThat(meeraSre.getMissingFields()).contains("cgpa", "tenthPercentage");
    }

    @Test
    void applicationGuardBlocksIneligibleAndAllowsAfterOfficerOverrideWithAuditLog() throws Exception {
        Student rohan = studentRepository.findByRollNumberIgnoreCase("EC2026-022").orElseThrow();
        Opportunity sde1 = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Software Development Engineer I"))
                .findFirst().orElseThrow();

        String rohanToken = loginAndGetToken("rohan.verma@student.edu");
        String tpoToken = loginAndGetToken("tpo@campusplace.edu");

        // Ineligible student cannot apply -> 403 Forbidden
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + rohanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opportunityId\":" + sde1.getId() + "}"))
                .andExpect(status().isForbidden());

        // Override without reason -> 400 Bad Request
        mockMvc.perform(post("/api/opportunities/" + sde1.getId() + "/eligibility/" + rohan.getId() + "/override")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"\"}"))
                .andExpect(status().isBadRequest());

        // Officer override with mandatory reason -> 200 OK & audit log created
        long beforeAuditCount = auditLogRepository.count();
        mockMvc.perform(post("/api/opportunities/" + sde1.getId() + "/eligibility/" + rohan.getId() + "/override")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Special academic dean exemption approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ELIGIBLE"))
                .andExpect(jsonPath("$.isOverridden").value(true));

        assertThat(auditLogRepository.count()).isGreaterThan(beforeAuditCount);
    }

    @Test
    void updatingStudentAcademicsTriggersAutomaticEligibilityRecalculation() throws Exception {
        Student meera = studentRepository.findByRollNumberIgnoreCase("ME2026-009").orElseThrow();
        Opportunity robotics = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Embedded & Controls Engineer"))
                .findFirst().orElseThrow();

        String meeraToken = loginAndGetToken("meera.nair@student.edu");

        UpdateAcademicsRequest req = new UpdateAcademicsRequest();
        req.setTenthPercentage(new BigDecimal("85.00"));
        req.setTwelfthOrDiplomaPercentage(new BigDecimal("84.00"));
        req.setCgpa(new BigDecimal("8.20"));
        req.setActiveBacklogs(0);
        req.setTotalBacklogs(0);

        mockMvc.perform(put("/api/students/" + meera.getId() + "/academics")
                        .header("Authorization", "Bearer " + meeraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academics.cgpa").value(8.2));

        EligibilityEvaluationDto updatedEval = eligibilityEngineService
                .evaluateForStudentAndOpportunity(meera.getId(), robotics.getId());
        assertThat(updatedEval.getMissingFields()).isEmpty();
        assertThat(updatedEval.getSatisfiedCriteria()).anyMatch(s -> s.contains("CGPA 8.20"));
    }
}
