package com.campusplace;

import com.campusplace.domain.entity.Application;
import com.campusplace.domain.entity.Opportunity;
import com.campusplace.domain.entity.User;
import com.campusplace.domain.enums.InterviewMode;
import com.campusplace.domain.enums.InterviewStatus;
import com.campusplace.dto.auth.AuthDtos.LoginRequest;
import com.campusplace.dto.interview.InterviewDtos.*;
import com.campusplace.repository.ApplicationRepository;
import com.campusplace.repository.OpportunityRepository;
import com.campusplace.repository.UserRepository;
import com.campusplace.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class InterviewSchedulingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuthService authService;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private UserRepository userRepository;

    private String login(String email) {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword("Password@123");
        return authService.login(req).getAccessToken();
    }

    @Test
    void enforcesModeValidationConflictDetectionRescheduleAndCancellationSlotFreeing() throws Exception {
        String tpoToken = login("tpo@campusplace.edu");
        Opportunity sde1 = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Software Development Engineer I"))
                .findFirst().orElseThrow();
        List<Application> apps = applicationRepository.findByOpportunity_IdOrderByAppliedAtDesc(sde1.getId());
        Application diyaApp = apps.stream()
                .filter(a -> a.getStudent().getRollNumber().equals("IT2026-014"))
                .findFirst().orElseThrow();
        User interviewer = userRepository.findByEmailIgnoreCase("recruiter.acme@acme.com").orElseThrow();

        LocalDateTime start = LocalDateTime.now().plusDays(10).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusMinutes(45);

        // 1. ONLINE without meetingUrl -> 400 Bad Request
        ScheduleInterviewRequest invalidOnline = new ScheduleInterviewRequest();
        invalidOnline.setOpportunityId(sde1.getId());
        invalidOnline.setTitle("Invalid Online");
        invalidOnline.setMode(InterviewMode.ONLINE);
        invalidOnline.setStartTime(start);
        invalidOnline.setEndTime(end);
        invalidOnline.setApplicationIds(List.of(diyaApp.getId()));
        invalidOnline.setInterviewerUserIds(List.of(interviewer.getId()));

        mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOnline)))
                .andExpect(status().isBadRequest());

        // 2. Valid ONLINE schedule -> 200 OK
        invalidOnline.setTitle("Valid SDE-I Round");
        invalidOnline.setMeetingUrl("https://meet.acme.example.com/diya-r1");
        String body = mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOnline)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn().getResponse().getContentAsString();

        InterviewResponse created = objectMapper.readValue(body, InterviewResponse.class);

        // 3. Overlapping slot for same interviewer/candidate -> 409 Conflict
        mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOnline)))
                .andExpect(status().isConflict());

        // 4. Reschedule to free slot -> RESCHEDULED and rescheduleCount=1
        RescheduleRequest resched = new RescheduleRequest();
        resched.setStartTime(start.plusHours(3));
        resched.setEndTime(end.plusHours(3));
        resched.setReason("Panelist shifted time");

        mockMvc.perform(patch("/api/interviews/" + created.getId() + "/reschedule")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resched)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(InterviewStatus.RESCHEDULED.name()))
                .andExpect(jsonPath("$.rescheduleCount").value(1));

        // 5. Cancel -> CANCELLED, freeing slot so re-booking works
        mockMvc.perform(patch("/api/interviews/" + created.getId() + "/cancel")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Drive rescheduled to next week\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // 6. Re-book previously freed slot -> 200 OK
        mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOnline)))
                .andExpect(status().isOk());
    }

    @Test
    void deterministicAutoScheduleAllocatesSlotsAndReportsExactConflictsWhenWindowFull() throws Exception {
        String tpoToken = login("tpo@campusplace.edu");
        Opportunity sde1 = opportunityRepository.findAll().stream()
                .filter(o -> o.getTitle().equals("Software Development Engineer I"))
                .findFirst().orElseThrow();
        List<Application> apps = applicationRepository.findByOpportunity_IdOrderByAppliedAtDesc(sde1.getId());
        assertThat(apps).hasSizeGreaterThanOrEqualTo(2);

        User singleInterviewer = userRepository.findByEmailIgnoreCase("recruiter.acme@acme.com").orElseThrow();
        LocalDateTime winStart = LocalDateTime.now().plusDays(14).withHour(9).withMinute(0).withSecond(0).withNano(0);
        // Window fits only ONE 45-min interview (09:00-09:45), second candidate cannot fit
        LocalDateTime winEnd = winStart.plusMinutes(50);

        AutoScheduleRequest autoReq = new AutoScheduleRequest();
        autoReq.setOpportunityId(sde1.getId());
        autoReq.setTitlePrefix("Auto SDE-I");
        autoReq.setMode(InterviewMode.OFFLINE);
        autoReq.setWindowStart(winStart);
        autoReq.setWindowEnd(winEnd);
        autoReq.setDurationMinutes(45);
        autoReq.setBufferMinutes(10);
        autoReq.setVenue("Placement Cell");
        autoReq.setBuilding("Block A");
        autoReq.setRoomNumber("R-101");
        autoReq.setApplicationIds(apps.stream().map(Application::getId).toList());
        autoReq.setInterviewerUserIds(List.of(singleInterviewer.getId()));

        String respJson = mockMvc.perform(post("/api/interviews/auto-schedule")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(autoReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        AutoScheduleResponse resp = objectMapper.readValue(respJson, AutoScheduleResponse.class);
        assertThat(resp.getScheduled()).hasSize(1);
        assertThat(resp.getUnscheduled()).hasSize(1);
        assertThat(resp.getUnscheduled().get(0).getReason()).contains("unavailable");
    }
}
