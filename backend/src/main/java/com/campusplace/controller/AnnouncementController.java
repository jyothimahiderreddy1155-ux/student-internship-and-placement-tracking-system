package com.campusplace.controller;

import com.campusplace.domain.entity.AcademicBatch;
import com.campusplace.domain.entity.Announcement;
import com.campusplace.domain.entity.Branch;
import com.campusplace.domain.entity.User;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import com.campusplace.service.AuditLogService;
import com.campusplace.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementRepository announcementRepository;
    private final BranchRepository branchRepository;
    private final AcademicBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<List<Announcement>> list() {
        return ResponseEntity.ok(announcementRepository.findAllByOrderByIsPinnedDescCreatedAtDesc());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<Announcement> create(
            @Valid @RequestBody CreateAnnouncementRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        User author = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Branch branch = req.getTargetBranchId() != null
                ? branchRepository.findById(req.getTargetBranchId()).orElseThrow(() -> new ResourceNotFoundException("Branch not found"))
                : null;
        AcademicBatch batch = req.getTargetBatchId() != null
                ? batchRepository.findById(req.getTargetBatchId()).orElseThrow(() -> new ResourceNotFoundException("Batch not found"))
                : null;

        Announcement saved = announcementRepository.save(Announcement.builder()
                .title(req.getTitle().trim())
                .content(req.getContent().trim())
                .targetRole(req.getTargetRole())
                .targetBranch(branch)
                .targetBatch(batch)
                .isPinned(req.isPinned())
                .createdBy(author)
                .build());

        notificationService.notifyAnnouncementAudience(saved);
        auditLogService.log("ANNOUNCEMENT_PUBLISHED", "ANNOUNCEMENT", String.valueOf(saved.getId()), null, saved.getTitle());
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        announcementRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @Data
    public static class CreateAnnouncementRequest {
        @NotBlank private String title;
        @NotBlank private String content;
        private String targetRole;
        private Long targetBranchId;
        private Long targetBatchId;
        private boolean pinned;
    }
}
