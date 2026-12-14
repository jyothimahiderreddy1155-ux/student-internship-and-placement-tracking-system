package com.campusplace.controller;

import com.campusplace.domain.entity.Resume;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.ResumeService;
import com.campusplace.service.ResumeService.ResumeDownload;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Resume>> listMyResumes(@AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(resumeService.getMyResumes(actor));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Resume> uploadResume(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "false") boolean primary,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(resumeService.uploadResume(file, title, primary, actor));
    }

    @PatchMapping("/{resumeId}/primary")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Resume> setPrimary(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(resumeService.setPrimary(resumeId, actor));
    }

    @DeleteMapping("/{resumeId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> deleteResume(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal UserPrincipal actor) {
        resumeService.deleteResume(resumeId, actor);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{resumeId}/download")
    public ResponseEntity<Resource> downloadResume(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal UserPrincipal actor) {
        ResumeDownload dl = resumeService.downloadResume(resumeId, actor);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.resume().getOriginalFilename() + "\"")
                .body(dl.resource());
    }
}
