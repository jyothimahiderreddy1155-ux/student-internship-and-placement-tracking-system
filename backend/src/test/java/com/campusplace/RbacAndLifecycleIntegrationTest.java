package com.campusplace;

import com.campusplace.domain.entity.Application;
import com.campusplace.domain.enums.ApplicationStatus;
import com.campusplace.dto.auth.AuthDtos.LoginRequest;
import com.campusplace.repository.ApplicationRepository;
import com.campusplace.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RbacAndLifecycleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private ApplicationRepository applicationRepository;

    private String login(String email) {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword("Password@123");
        return authService.login(req).getAccessToken();
    }

    @Test
    void enforcesRoleBasedAccessControlsAcrossProtectedEndpoints() throws Exception {
        String studentToken = login("aarav.sharma@student.edu");
        String adminToken = login("admin@campusplace.edu");

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());

        // Student accessing admin users -> 403 Forbidden
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Admin accessing admin users -> 200 OK
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists());
    }

    @Test
    void applicationStateMachineRejectsInvalidTransitions() throws Exception {
        String tpoToken = login("tpo@campusplace.edu");
        Application app = applicationRepository.findAll().stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SHORTLISTED)
                .findFirst().orElseThrow();

        // Reject first
        mockMvc.perform(patch("/api/applications/" + app.getId() + "/status")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"REJECTED\",\"remarks\":\"Did not clear round\"}"))
                .andExpect(status().isOk());

        // Attempting REJECTED -> SELECTED must fail with 400 Bad Request
        mockMvc.perform(patch("/api/applications/" + app.getId() + "/status")
                        .header("Authorization", "Bearer " + tpoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"SELECTED\",\"remarks\":\"Invalid jump\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resumeUploadValidatesPdfMagicBytes() throws Exception {
        String studentToken = login("aarav.sharma@student.edu");

        // Fake PDF without %PDF- signature -> 400 Bad Request
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf",
                "Not a real PDF payload".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/resumes")
                        .file(fakePdf)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        // Valid %PDF- header -> 200 OK
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf",
                "%PDF-1.4\n1 0 obj<<>>endobj\n%%EOF".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart("/api/resumes")
                        .file(validPdf)
                        .param("title", "Updated Resume")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Resume"));
    }
}
