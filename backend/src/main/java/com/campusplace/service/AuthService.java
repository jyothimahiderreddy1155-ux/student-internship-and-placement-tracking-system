package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import com.campusplace.domain.enums.PlacementStatus;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.auth.AuthDtos.*;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.CustomUserDetailsService;
import com.campusplace.security.JwtTokenProvider;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final BranchRepository branchRepository;
    private final AcademicBatchRepository batchRepository;
    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail().trim(), req.getPassword()));
        User user = userRepository.findByEmailIgnoreCase(req.getEmail().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        UserPrincipal principal = new UserPrincipal(user);
        return AuthResponse.builder()
                .accessToken(jwtTokenProvider.generateAccessToken(principal))
                .refreshToken(jwtTokenProvider.generateRefreshToken(principal))
                .user(toUserSummary(user))
                .build();
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        RoleName targetRole = req.getRole() != null ? req.getRole() : RoleName.STUDENT;
        if (targetRole == RoleName.ADMIN || targetRole == RoleName.PLACEMENT_OFFICER) {
            throw new BusinessRuleException("Self-registration is only permitted for Students and Recruiters");
        }

        Role role = roleRepository.findByName(targetRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + targetRole));

        User user = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .fullName(req.getFullName().trim())
                .phone(req.getPhone())
                .role(role)
                .isActive(true)
                .isEmailVerified(false)
                .build());

        if (targetRole == RoleName.STUDENT) {
            if (req.getRollNumber() == null || req.getRollNumber().isBlank() || req.getBranchId() == null || req.getBatchId() == null) {
                throw new BusinessRuleException("Roll number, branch, and batch are required for student registration");
            }
            if (studentRepository.existsByRollNumberIgnoreCase(req.getRollNumber().trim())) {
                throw new ConflictException("A student with this roll number already exists");
            }
            Branch branch = branchRepository.findById(req.getBranchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
            AcademicBatch batch = batchRepository.findById(req.getBatchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Academic batch not found"));
            Student student = studentRepository.save(Student.builder()
                    .user(user)
                    .rollNumber(req.getRollNumber().trim().toUpperCase())
                    .branch(branch)
                    .batch(batch)
                    .placementStatus(PlacementStatus.UNPLACED)
                    .build());
            academicsRepository.save(StudentAcademics.builder().student(student).isVerified(false).build());
        } else if (targetRole == RoleName.RECRUITER) {
            Company company;
            if (req.getCompanyId() != null) {
                company = companyRepository.findById(req.getCompanyId())
                        .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
            } else if (req.getCompanyName() != null && !req.getCompanyName().isBlank()) {
                company = companyRepository.findByNameIgnoreCase(req.getCompanyName().trim())
                        .orElseGet(() -> companyRepository.save(Company.builder()
                                .name(req.getCompanyName().trim())
                                .verificationStatus(CompanyVerificationStatus.PENDING_VERIFICATION)
                                .build()));
            } else {
                throw new BusinessRuleException("Company selection or company name is required for recruiter registration");
            }
            recruiterRepository.save(Recruiter.builder()
                    .user(user)
                    .company(company)
                    .designation(req.getDesignation())
                    .isApproved(true)
                    .build());
        }

        auditLogService.log("USER_REGISTERED", "USER", String.valueOf(user.getId()), null,
                "email=" + user.getEmail() + ",role=" + targetRole);

        UserPrincipal principal = new UserPrincipal(user);
        return AuthResponse.builder()
                .accessToken(jwtTokenProvider.generateAccessToken(principal))
                .refreshToken(jwtTokenProvider.generateRefreshToken(principal))
                .user(toUserSummary(user))
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest req) {
        if (!jwtTokenProvider.validateToken(req.getRefreshToken())
                || !"REFRESH".equals(jwtTokenProvider.getTokenType(req.getRefreshToken()))) {
            throw new BusinessRuleException("Invalid or expired refresh token");
        }
        String email = jwtTokenProvider.getEmail(req.getRefreshToken());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BusinessRuleException("Account is inactive");
        }
        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(email);
        return AuthResponse.builder()
                .accessToken(jwtTokenProvider.generateAccessToken(principal))
                .refreshToken(jwtTokenProvider.generateRefreshToken(principal))
                .user(toUserSummary(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    public UserSummary toUserSummary(User user) {
        Long studentId = null;
        Long recruiterId = null;
        Long companyId = null;
        if (user.getRole().getName() == RoleName.STUDENT) {
            studentId = studentRepository.findByUser_Id(user.getId()).map(Student::getId).orElse(null);
        } else if (user.getRole().getName() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(user.getId()).orElse(null);
            if (r != null) {
                recruiterId = r.getId();
                companyId = r.getCompany().getId();
            }
        }
        return UserSummary.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole().getName())
                .isActive(user.getIsActive())
                .studentId(studentId)
                .recruiterId(recruiterId)
                .companyId(companyId)
                .build();
    }
}
