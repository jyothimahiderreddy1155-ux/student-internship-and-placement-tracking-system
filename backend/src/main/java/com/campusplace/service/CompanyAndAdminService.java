package com.campusplace.service;

import com.campusplace.domain.entity.*;
import com.campusplace.domain.enums.CompanyVerificationStatus;
import com.campusplace.domain.enums.PlacementStatus;
import com.campusplace.domain.enums.RoleName;
import com.campusplace.dto.auth.AuthDtos.UserSummary;
import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ConflictException;
import com.campusplace.exception.ForbiddenException;
import com.campusplace.exception.ResourceNotFoundException;
import com.campusplace.repository.*;
import com.campusplace.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyAndAdminService {

    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentRepository studentRepository;
    private final StudentAcademicsRepository academicsRepository;
    private final DepartmentRepository departmentRepository;
    private final BranchRepository branchRepository;
    private final AcademicBatchRepository batchRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    // --- Companies ---

    @Transactional(readOnly = true)
    public List<Company> listCompanies() {
        return companyRepository.findAll();
    }

    @Transactional
    public Company createCompany(Company input, UserPrincipal actor) {
        if (companyRepository.existsByNameIgnoreCase(input.getName().trim())) {
            throw new ConflictException("Company with this name already exists");
        }
        CompanyVerificationStatus status = (actor.getRole() == RoleName.PLACEMENT_OFFICER || actor.getRole() == RoleName.ADMIN)
                ? CompanyVerificationStatus.VERIFIED
                : CompanyVerificationStatus.PENDING_VERIFICATION;
        User verifier = status == CompanyVerificationStatus.VERIFIED
                ? userRepository.findById(actor.getId()).orElse(null)
                : null;
        Company saved = companyRepository.save(Company.builder()
                .name(input.getName().trim())
                .industry(input.getIndustry())
                .website(input.getWebsite())
                .headquarters(input.getHeadquarters())
                .description(input.getDescription())
                .verificationStatus(status)
                .verifiedBy(verifier)
                .verifiedAt(status == CompanyVerificationStatus.VERIFIED ? LocalDateTime.now() : null)
                .build());
        auditLogService.log("COMPANY_CREATED", "COMPANY", String.valueOf(saved.getId()), null,
                "name=" + saved.getName() + ",status=" + saved.getVerificationStatus());
        return saved;
    }

    @Transactional
    public Company updateCompany(Long companyId, Company input, UserPrincipal actor) {
        Company existing = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        if (actor.getRole() == RoleName.RECRUITER) {
            Recruiter r = recruiterRepository.findByUser_Id(actor.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (!r.getCompany().getId().equals(companyId)) {
                throw new ForbiddenException("Cannot edit another company's profile");
            }
        }
        existing.setName(input.getName().trim());
        existing.setIndustry(input.getIndustry());
        existing.setWebsite(input.getWebsite());
        existing.setHeadquarters(input.getHeadquarters());
        existing.setDescription(input.getDescription());
        existing = companyRepository.save(existing);
        auditLogService.log("COMPANY_UPDATED", "COMPANY", String.valueOf(companyId), null, "name=" + existing.getName());
        return existing;
    }

    @Transactional
    public Company verifyCompany(Long companyId, CompanyVerificationStatus status, UserPrincipal actor) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        String prev = company.getVerificationStatus().name();
        User officer = userRepository.findById(actor.getId()).orElse(null);
        company.setVerificationStatus(status);
        if (status == CompanyVerificationStatus.VERIFIED) {
            company.setVerifiedBy(officer);
            company.setVerifiedAt(LocalDateTime.now());
        }
        company = companyRepository.save(company);

        for (Recruiter r : recruiterRepository.findByCompany_Id(companyId)) {
            notificationService.notifyUser(r.getUser(),
                    "Company Status Updated: " + status,
                    company.getName() + " verification status is now " + status + ".",
                    "COMPANY_VERIFICATION", "COMPANY", companyId);
        }

        auditLogService.log("COMPANY_VERIFICATION_CHANGED", "COMPANY", String.valueOf(companyId),
                "status=" + prev, "status=" + status);
        return company;
    }

    // --- Admin User Management ---

    @Transactional(readOnly = true)
    public List<UserSummary> listAllUsers() {
        return userRepository.findAll().stream().map(authService::toUserSummary).toList();
    }

    @Transactional
    public UserSummary createUser(String email, String password, String fullName, String phone,
                                  RoleName roleName, String rollNumber, Long branchId, Long batchId,
                                  Long companyId, String designation) {
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            throw new ConflictException("User email already exists");
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        User user = userRepository.save(User.builder()
                .email(normalized)
                .passwordHash(passwordEncoder.encode(password))
                .fullName(fullName.trim())
                .phone(phone)
                .role(role)
                .isActive(true)
                .isEmailVerified(true)
                .build());

        if (roleName == RoleName.STUDENT) {
            Branch branch = branchRepository.findById(branchId)
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
            AcademicBatch batch = batchRepository.findById(batchId)
                    .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
            if (studentRepository.existsByRollNumberIgnoreCase(rollNumber.trim())) {
                throw new ConflictException("Roll number already exists");
            }
            Student s = studentRepository.save(Student.builder()
                    .user(user).rollNumber(rollNumber.trim().toUpperCase())
                    .branch(branch).batch(batch).placementStatus(PlacementStatus.UNPLACED).build());
            academicsRepository.save(StudentAcademics.builder().student(s).isVerified(false).build());
        } else if (roleName == RoleName.RECRUITER) {
            Company company = companyRepository.findById(companyId)
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
            recruiterRepository.save(Recruiter.builder()
                    .user(user).company(company).designation(designation).isApproved(true).build());
        }

        auditLogService.log("ADMIN_USER_CREATED", "USER", String.valueOf(user.getId()), null,
                "email=" + normalized + ",role=" + roleName);
        return authService.toUserSummary(user);
    }

    @Transactional
    public UserSummary updateUserStatus(Long userId, boolean active, UserPrincipal actor) {
        if (userId.equals(actor.getId()) && !active) {
            throw new BusinessRuleException("Administrators cannot deactivate their own active session account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        boolean prev = Boolean.TRUE.equals(user.getIsActive());
        user.setIsActive(active);
        user = userRepository.save(user);
        auditLogService.log("USER_STATUS_CHANGED", "USER", String.valueOf(userId),
                "isActive=" + prev, "isActive=" + active);
        return authService.toUserSummary(user);
    }

    @Transactional
    public UserSummary updateUserRoleAndDetails(Long userId, String fullName, String phone, RoleName roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (fullName != null && !fullName.isBlank()) user.setFullName(fullName.trim());
        if (phone != null) user.setPhone(phone);
        if (roleName != null) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
            user.setRole(role);
        }
        user = userRepository.save(user);
        auditLogService.log("ADMIN_USER_UPDATED", "USER", String.valueOf(userId), null,
                "name=" + user.getFullName() + ",role=" + user.getRole().getName());
        return authService.toUserSummary(user);
    }

    // --- Master Academic Data ---

    @Transactional(readOnly = true)
    public List<Department> listDepartments() { return departmentRepository.findAll(); }

    @Transactional
    public Department createDepartment(String code, String name) {
        if (departmentRepository.existsByCodeIgnoreCase(code.trim())) {
            throw new ConflictException("Department code already exists");
        }
        Department d = departmentRepository.save(Department.builder()
                .code(code.trim().toUpperCase()).name(name.trim()).build());
        auditLogService.log("DEPARTMENT_CREATED", "DEPARTMENT", String.valueOf(d.getId()), null, d.getCode());
        return d;
    }

    @Transactional(readOnly = true)
    public List<Branch> listBranches() { return branchRepository.findAll(); }

    @Transactional
    public Branch createBranch(Long departmentId, String code, String name, String degreeType) {
        if (branchRepository.existsByCodeIgnoreCase(code.trim())) {
            throw new ConflictException("Branch code already exists");
        }
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Branch b = branchRepository.save(Branch.builder()
                .department(dept).code(code.trim().toUpperCase())
                .name(name.trim()).degreeType(degreeType.trim()).build());
        auditLogService.log("BRANCH_CREATED", "BRANCH", String.valueOf(b.getId()), null, b.getCode());
        return b;
    }

    @Transactional(readOnly = true)
    public List<AcademicBatch> listBatches() { return batchRepository.findAll(); }

    @Transactional
    public AcademicBatch createBatch(Integer graduationYear, String label, boolean isActive) {
        if (batchRepository.existsByGraduationYear(graduationYear)) {
            throw new ConflictException("Batch for graduation year " + graduationYear + " already exists");
        }
        AcademicBatch batch = batchRepository.save(AcademicBatch.builder()
                .graduationYear(graduationYear).label(label.trim()).isActive(isActive).build());
        auditLogService.log("BATCH_CREATED", "ACADEMIC_BATCH", String.valueOf(batch.getId()), null, String.valueOf(graduationYear));
        return batch;
    }
}
