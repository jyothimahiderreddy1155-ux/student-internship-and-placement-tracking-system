package com.campusplace.service;

import com.campusplace.domain.entity.Application;
import com.campusplace.domain.entity.Recruiter;
import com.campusplace.domain.entity.Resume;
import com.campusplace.domain.entity.Student;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.ApplicationRepository;
import com.campusplace.repository.RecruiterRepository;
import com.campusplace.repository.ResumeRepository;
import com.campusplace.repository.StudentRepository;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final RecruiterRepository recruiterRepository;
    private final FileStorageService storageService;
    private final PlatformSettingService settingService;
    private final EligibilityEngineService eligibilityEngineService;
    private final AuditLogService auditLogService;

    @Transactional
    public Resume uploadResume(MultipartFile file, String title, boolean setPrimary, UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ForbiddenException("Only students can upload resumes"));
        validatePdf(file);

        String storageKey = storageService.storePdf(file);
        boolean shouldBePrimary = setPrimary || resumeRepository.countByStudent_Id(student.getId()) == 0;
        if (shouldBePrimary) {
            clearPrimary(student.getId());
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf";
        String resolvedTitle = (title != null && !title.isBlank()) ? title.trim() : originalName.replaceAll("\\.pdf$", "");

        Resume resume = resumeRepository.save(Resume.builder()
                .student(student)
                .title(resolvedTitle)
                .originalFilename(originalName)
                .storageKey(storageKey)
                .mimeType("application/pdf")
                .fileSizeBytes(file.getSize())
                .isPrimary(shouldBePrimary)
                .build());

        eligibilityEngineService.recalculateForStudent(student.getId());
        auditLogService.log("RESUME_UPLOADED", "RESUME", String.valueOf(resume.getId()), null,
                "student=" + student.getRollNumber() + ",filename=" + originalName);
        return resume;
    }

    @Transactional
    public Resume setPrimary(Long resumeId, UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ForbiddenException("Only students can update resumes"));
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        if (!resume.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot modify another student's resume");
        }
        clearPrimary(student.getId());
        resume.setIsPrimary(true);
        return resumeRepository.save(resume);
    }

    @Transactional
    public void deleteResume(Long resumeId, UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ForbiddenException("Only students can delete resumes"));
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        if (!resume.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot delete another student's resume");
        }
        if (applicationRepository.existsByResume_Id(resumeId)) {
            throw new ConflictException("Cannot delete a resume attached to an existing application");
        }
        String key = resume.getStorageKey();
        boolean wasPrimary = Boolean.TRUE.equals(resume.getIsPrimary());
        resumeRepository.delete(resume);
        storageService.deleteIfExists(key);

        if (wasPrimary) {
            List<Resume> remaining = resumeRepository.findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(student.getId());
            if (!remaining.isEmpty()) {
                Resume next = remaining.get(0);
                next.setIsPrimary(true);
                resumeRepository.save(next);
            }
        }
        eligibilityEngineService.recalculateForStudent(student.getId());
        auditLogService.log("RESUME_DELETED", "RESUME", String.valueOf(resumeId), key, null);
    }

    @Transactional(readOnly = true)
    public List<Resume> getMyResumes(UserPrincipal actor) {
        Student student = studentRepository.findByUser_Id(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return resumeRepository.findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(student.getId());
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(Long resumeId, UserPrincipal actor) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        enforceDownloadAccess(resume, actor);
        Resource resource = storageService.loadAsResource(resume.getStorageKey());
        return new ResumeDownload(resume, resource);
    }

    private void enforceDownloadAccess(Resume resume, UserPrincipal actor) {
        if (actor.getRole() == RoleName.ADMIN || actor.getRole() == RoleName.PLACEMENT_OFFICER) {
            return;
        }
        if (actor.getRole() == RoleName.STUDENT) {
            if (!resume.getStudent().getUser().getId().equals(actor.getId())) {
                throw new ForbiddenException("You can only download your own resumes");
            }
            return;
        }
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            List<Application> companyApps = applicationRepository
                    .findByOpportunity_Company_IdOrderByAppliedAtDesc(recruiter.getCompany().getId());
            boolean hasApplied = companyApps.stream()
                    .anyMatch(a -> a.getStudent().getId().equals(resume.getStudent().getId()));
            if (!hasApplied) {
                throw new ForbiddenException("Recruiters can only download resumes of applicants to their company's opportunities");
            }
            return;
        }
        throw new ForbiddenException("Unauthorized resume access");
    }

    private void clearPrimary(Long studentId) {
        List<Resume> resumes = resumeRepository.findByStudent_IdOrderByIsPrimaryDescUploadedAtDesc(studentId);
        for (Resume r : resumes) {
            if (Boolean.TRUE.equals(r.getIsPrimary())) {
                r.setIsPrimary(false);
                resumeRepository.save(r);
            }
        }
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Please attach a valid PDF file");
        }
        int maxMb = settingService.getInt("max_resume_size_mb", 5);
        long maxBytes = (long) maxMb * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException("Resume exceeds maximum allowed size of " + maxMb + " MB");
        }
        String ct = file.getContentType();
        if (ct == null || !ct.equalsIgnoreCase("application/pdf")) {
            throw new BusinessRuleException("Only PDF files (application/pdf) are accepted");
        }
        byte[] header = new byte[5];
        try (InputStream in = file.getInputStream()) {
            int read = in.read(header);
            if (read < 5 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F' || header[4] != '-') {
                throw new BusinessRuleException("Invalid PDF file signature (%PDF- header missing)");
            }
        } catch (IOException ex) {
            throw new BusinessRuleException("Unable to inspect uploaded file");
        }
    }

    public record ResumeDownload(Resume resume, Resource resource) {}
}
