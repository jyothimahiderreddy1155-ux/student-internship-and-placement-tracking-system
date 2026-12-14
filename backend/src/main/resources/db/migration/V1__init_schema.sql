-- V1__init_schema.sql
-- Student Internship and Placement Tracking System Schema (MySQL 8.x InnoDB / UTF-8)

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    role_id BIGINT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_users_role (role_id),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE branches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    degree_type VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_branches_department FOREIGN KEY (department_id) REFERENCES departments(id),
    INDEX idx_branches_dept (department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE academic_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    graduation_year INT NOT NULL UNIQUE,
    label VARCHAR(50) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(190) NOT NULL UNIQUE,
    industry VARCHAR(120),
    website VARCHAR(255),
    headquarters VARCHAR(150),
    description TEXT,
    verification_status VARCHAR(40) NOT NULL DEFAULT 'PENDING_VERIFICATION',
    verified_by_user_id BIGINT NULL,
    verified_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_companies_verified_by FOREIGN KEY (verified_by_user_id) REFERENCES users(id),
    INDEX idx_companies_status (verification_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE recruiters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    company_id BIGINT NOT NULL,
    designation VARCHAR(120),
    is_approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_recruiters_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_recruiters_company FOREIGN KEY (company_id) REFERENCES companies(id),
    INDEX idx_recruiters_company (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE opportunities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    opportunity_type VARCHAR(30) NOT NULL,
    description TEXT,
    compensation_amount DECIMAL(12,2),
    compensation_unit VARCHAR(30) NOT NULL,
    location VARCHAR(150),
    work_mode VARCHAR(30) NOT NULL,
    vacancies INT NOT NULL DEFAULT 1,
    application_open_at DATETIME NULL,
    application_close_at DATETIME NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    cancellation_reason VARCHAR(500),
    approved_by_user_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_opp_company FOREIGN KEY (company_id) REFERENCES companies(id),
    CONSTRAINT fk_opp_created_by FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_opp_approved_by FOREIGN KEY (approved_by_user_id) REFERENCES users(id),
    INDEX idx_opp_status (status),
    INDEX idx_opp_company (company_id),
    INDEX idx_opp_type (opportunity_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    roll_number VARCHAR(50) NOT NULL UNIQUE,
    branch_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    placement_status VARCHAR(30) NOT NULL DEFAULT 'UNPLACED',
    placed_opportunity_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_students_branch FOREIGN KEY (branch_id) REFERENCES branches(id),
    CONSTRAINT fk_students_batch FOREIGN KEY (batch_id) REFERENCES academic_batches(id),
    CONSTRAINT fk_students_placed_opp FOREIGN KEY (placed_opportunity_id) REFERENCES opportunities(id),
    INDEX idx_students_branch_batch (branch_id, batch_id),
    INDEX idx_students_placement_status (placement_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_academics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL UNIQUE,
    tenth_percentage DECIMAL(5,2),
    twelfth_or_diploma_percentage DECIMAL(5,2),
    cgpa DECIMAL(4,2),
    active_backlogs INT,
    total_backlogs INT,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by_user_id BIGINT NULL,
    verified_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_academics_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_academics_verified_by FOREIGN KEY (verified_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    proficiency_level VARCHAR(40) NOT NULL,
    years_experience DECIMAL(4,1) DEFAULT 0.0,
    CONSTRAINT fk_skills_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT uq_student_skill UNIQUE (student_id, skill_name),
    INDEX idx_skills_name (skill_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    title VARCHAR(190) NOT NULL,
    issuing_organization VARCHAR(150) NOT NULL,
    issue_date DATE,
    expiry_date DATE,
    credential_url VARCHAR(500),
    CONSTRAINT fk_certs_student FOREIGN KEY (student_id) REFERENCES students(id),
    INDEX idx_certs_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    title VARCHAR(190) NOT NULL,
    description TEXT,
    tech_stack VARCHAR(500),
    project_url VARCHAR(500),
    start_date DATE,
    end_date DATE,
    CONSTRAINT fk_projects_student FOREIGN KEY (student_id) REFERENCES students(id),
    INDEX idx_projects_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE resumes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    mime_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resumes_student FOREIGN KEY (student_id) REFERENCES students(id),
    INDEX idx_resumes_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE eligibility_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    opportunity_id BIGINT NOT NULL UNIQUE,
    min_cgpa DECIMAL(4,2),
    max_active_backlogs INT,
    max_total_backlogs INT,
    min_tenth_percentage DECIMAL(5,2),
    min_twelfth_or_diploma_percentage DECIMAL(5,2),
    allowed_branches_json TEXT,
    allowed_graduation_years_json TEXT,
    required_skills_json TEXT,
    required_certifications_json TEXT,
    custom_conditions_json TEXT,
    allow_officer_override BOOLEAN NOT NULL DEFAULT TRUE,
    rule_version INT NOT NULL DEFAULT 1,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rules_opp FOREIGN KEY (opportunity_id) REFERENCES opportunities(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE eligibility_evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    opportunity_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    is_overridden BOOLEAN NOT NULL DEFAULT FALSE,
    override_reason VARCHAR(500),
    overridden_by_user_id BIGINT NULL,
    rule_version INT NOT NULL DEFAULT 1,
    details_json TEXT,
    evaluated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_eval_opp FOREIGN KEY (opportunity_id) REFERENCES opportunities(id),
    CONSTRAINT fk_eval_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_eval_overridden_by FOREIGN KEY (overridden_by_user_id) REFERENCES users(id),
    CONSTRAINT uq_eval_opp_student UNIQUE (opportunity_id, student_id),
    INDEX idx_eval_opp_student (opportunity_id, student_id),
    INDEX idx_eval_student_status (student_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    opportunity_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    resume_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'APPLIED',
    recruiter_notes TEXT,
    officer_remarks TEXT,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_app_opp FOREIGN KEY (opportunity_id) REFERENCES opportunities(id),
    CONSTRAINT fk_app_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_app_resume FOREIGN KEY (resume_id) REFERENCES resumes(id),
    CONSTRAINT uq_app_opp_student UNIQUE (opportunity_id, student_id),
    INDEX idx_app_status (status),
    INDEX idx_app_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE application_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    from_status VARCHAR(40),
    to_status VARCHAR(40) NOT NULL,
    changed_by_user_id BIGINT NULL,
    remarks VARCHAR(500),
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hist_app FOREIGN KEY (application_id) REFERENCES applications(id),
    CONSTRAINT fk_hist_user FOREIGN KEY (changed_by_user_id) REFERENCES users(id),
    INDEX idx_hist_app (application_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE recruitment_rounds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    opportunity_id BIGINT NOT NULL,
    round_number INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    round_type VARCHAR(40) NOT NULL,
    scheduled_date DATETIME NULL,
    notes VARCHAR(500),
    CONSTRAINT fk_round_opp FOREIGN KEY (opportunity_id) REFERENCES opportunities(id),
    CONSTRAINT uq_round_opp_num UNIQUE (opportunity_id, round_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE interview_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    opportunity_id BIGINT NOT NULL,
    round_id BIGINT NULL,
    title VARCHAR(200) NOT NULL,
    mode VARCHAR(30) NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    meeting_url VARCHAR(500),
    platform_name VARCHAR(80),
    venue VARCHAR(150),
    building VARCHAR(120),
    room_number VARCHAR(60),
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    reschedule_count INT NOT NULL DEFAULT 0,
    cancellation_reason VARCHAR(500),
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_int_opp FOREIGN KEY (opportunity_id) REFERENCES opportunities(id),
    CONSTRAINT fk_int_round FOREIGN KEY (round_id) REFERENCES recruitment_rounds(id),
    CONSTRAINT fk_int_created_by FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    INDEX idx_int_time_status (start_time, end_time, status),
    INDEX idx_int_opp (opportunity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE interview_participants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    interview_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    participant_role VARCHAR(30) NOT NULL,
    application_id BIGINT NULL,
    attendance_status VARCHAR(30) NOT NULL DEFAULT 'INVITED',
    CONSTRAINT fk_part_int FOREIGN KEY (interview_id) REFERENCES interview_schedules(id),
    CONSTRAINT fk_part_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_part_app FOREIGN KEY (application_id) REFERENCES applications(id),
    CONSTRAINT uq_part_int_user UNIQUE (interview_id, user_id),
    INDEX idx_part_user (user_id),
    INDEX idx_part_app (application_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE interview_feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    interview_id BIGINT NOT NULL,
    application_id BIGINT NOT NULL,
    interviewer_user_id BIGINT NOT NULL,
    technical_score INT,
    communication_score INT,
    problem_solving_score INT,
    overall_rating INT NOT NULL,
    recommendation VARCHAR(40) NOT NULL,
    comments TEXT,
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fb_int FOREIGN KEY (interview_id) REFERENCES interview_schedules(id),
    CONSTRAINT fk_fb_app FOREIGN KEY (application_id) REFERENCES applications(id),
    CONSTRAINT fk_fb_interviewer FOREIGN KEY (interviewer_user_id) REFERENCES users(id),
    CONSTRAINT uq_fb_int_app_interviewer UNIQUE (interview_id, application_id, interviewer_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE interviewer_availability (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    availability_type VARCHAR(30) NOT NULL DEFAULT 'UNAVAILABLE',
    reason VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_avail_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_avail_user_time (user_id, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    reference_entity VARCHAR(60),
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_notif_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    target_role VARCHAR(40),
    target_branch_id BIGINT NULL,
    target_batch_id BIGINT NULL,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ann_branch FOREIGN KEY (target_branch_id) REFERENCES branches(id),
    CONSTRAINT fk_ann_batch FOREIGN KEY (target_batch_id) REFERENCES academic_batches(id),
    CONSTRAINT fk_ann_user FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    INDEX idx_ann_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    actor_email VARCHAR(190),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80),
    before_summary TEXT,
    after_summary TEXT,
    ip_address VARCHAR(64),
    request_uri VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE platform_settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(300),
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
