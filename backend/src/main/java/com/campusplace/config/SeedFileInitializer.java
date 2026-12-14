package com.campusplace.config;

import com.campusplace.domain.entity.Opportunity;
import com.campusplace.domain.entity.Resume;
import com.campusplace.domain.entity.Student;
import com.campusplace.repository.EligibilityEvaluationRepository;
import com.campusplace.repository.OpportunityRepository;
import com.campusplace.repository.ResumeRepository;
import com.campusplace.repository.StudentRepository;
import com.campusplace.service.EligibilityEngineService;
import com.campusplace.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeedFileInitializer implements ApplicationRunner {

    private final ResumeRepository resumeRepository;
    private final StudentRepository studentRepository;
    private final OpportunityRepository opportunityRepository;
    private final EligibilityEvaluationRepository evaluationRepository;
    private final FileStorageService fileStorageService;
    private final EligibilityEngineService eligibilityEngineService;

    private static final byte[] MINIMAL_PDF = ("%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n")
            .getBytes(StandardCharsets.US_ASCII);

    @Override
    public void run(ApplicationArguments args) {
        for (Resume resume : resumeRepository.findAll()) {
            try {
                fileStorageService.loadAsResource(resume.getStorageKey());
            } catch (Exception missing) {
                fileStorageService.storeBytes(resume.getStorageKey(), MINIMAL_PDF);
                log.info("Initialized sample PDF file for seeded resume key={}", resume.getStorageKey());
            }
        }

        if (evaluationRepository.count() == 0) {
            for (Student s : studentRepository.findAll()) {
                for (Opportunity o : opportunityRepository.findAll()) {
                    eligibilityEngineService.evaluateAndPersist(s, o);
                }
            }
            log.info("Initialized baseline eligibility evaluations for seeded students and opportunities");
        }
    }
}
