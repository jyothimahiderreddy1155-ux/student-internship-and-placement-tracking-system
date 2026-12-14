-- V2__seed_data.sql
-- Seed data for CampusPlace Student Internship and Placement Tracking System
-- Default password for all demo accounts: Password@123

INSERT INTO roles (name) VALUES
('ADMIN'),
('PLACEMENT_OFFICER'),
('STUDENT'),
('RECRUITER');

-- BCrypt hash of "Password@123"
INSERT INTO users (email, password_hash, full_name, phone, role_id, is_active, is_email_verified) VALUES
('admin@campusplace.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Dr. Arvind Kulkarni', '+91-9800000001', (SELECT id FROM roles WHERE name = 'ADMIN'), TRUE, TRUE),
('tpo@campusplace.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Prof. Sneha Deshmukh', '+91-9800000002', (SELECT id FROM roles WHERE name = 'PLACEMENT_OFFICER'), TRUE, TRUE),
('recruiter.acme@acme.com', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Vikram Mehta', '+91-9800000003', (SELECT id FROM roles WHERE name = 'RECRUITER'), TRUE, TRUE),
('recruiter.nova@novatech.io', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Ananya Iyer', '+91-9800000004', (SELECT id FROM roles WHERE name = 'RECRUITER'), TRUE, TRUE),
('recruiter.vertex@vertexrobotics.com', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Raghav Menon', '+91-9800000005', (SELECT id FROM roles WHERE name = 'RECRUITER'), TRUE, TRUE),
('aarav.sharma@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Aarav Sharma', '+91-9811111101', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('diya.patel@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Diya Patel', '+91-9811111102', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('rohan.verma@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Rohan Verma', '+91-9811111103', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('meera.nair@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Meera Nair', '+91-9811111104', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('kabir.singh@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Kabir Singh', '+91-9811111105', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('isha.rao@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Isha Rao', '+91-9811111106', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE),
('varun.joshi@student.edu', '$2a$10$yHnxVKoHJRMFi/ZeK1Yf2OIZPWQB2mBOLct2H0qfCD5Duhw6b11LS', 'Varun Joshi', '+91-9811111107', (SELECT id FROM roles WHERE name = 'STUDENT'), TRUE, TRUE);

INSERT INTO departments (code, name) VALUES
('CSE', 'Computer Science and Engineering'),
('IT', 'Information Technology'),
('ECE', 'Electronics and Communication Engineering'),
('MECH', 'Mechanical Engineering');

INSERT INTO branches (department_id, code, name, degree_type) VALUES
((SELECT id FROM departments WHERE code = 'CSE'), 'CSE', 'Computer Science & Engineering', 'B.Tech'),
((SELECT id FROM departments WHERE code = 'IT'), 'IT', 'Information Technology', 'B.Tech'),
((SELECT id FROM departments WHERE code = 'ECE'), 'ECE', 'Electronics & Communication', 'B.Tech'),
((SELECT id FROM departments WHERE code = 'MECH'), 'MECH', 'Mechanical Engineering', 'B.Tech'),
((SELECT id FROM departments WHERE code = 'CSE'), 'AIML', 'Artificial Intelligence & Machine Learning', 'B.Tech');

INSERT INTO academic_batches (graduation_year, label, is_active) VALUES
(2025, 'Batch 2025 (Graduated)', FALSE),
(2026, 'Batch 2026 (Current Placement)', TRUE),
(2027, 'Batch 2027 (Internship Cohort)', TRUE);

INSERT INTO companies (name, industry, website, headquarters, description, verification_status, verified_by_user_id, verified_at) VALUES
('Acme Cloud Systems', 'Cloud Infrastructure & SaaS', 'https://acme-cloud.example.com', 'Bengaluru', 'Enterprise distributed cloud platform and developer tooling.', 'VERIFIED', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-01 10:00:00'),
('NovaTech AI', 'Artificial Intelligence & FinTech', 'https://novatech.example.io', 'Hyderabad', 'Applied machine learning and real-time risk analytics.', 'VERIFIED', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-05 11:30:00'),
('Vertex Robotics', 'Autonomous Systems & Embedded', 'https://vertexrobotics.example.com', 'Pune', 'Industrial robotics, perception, and edge firmware.', 'PENDING_VERIFICATION', NULL, NULL);

INSERT INTO recruiters (user_id, company_id, designation, is_approved) VALUES
((SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), (SELECT id FROM companies WHERE name = 'Acme Cloud Systems'), 'Senior Talent Acquisition Partner', TRUE),
((SELECT id FROM users WHERE email = 'recruiter.nova@novatech.io'), (SELECT id FROM companies WHERE name = 'NovaTech AI'), 'University Recruiting Lead', TRUE),
((SELECT id FROM users WHERE email = 'recruiter.vertex@vertexrobotics.com'), (SELECT id FROM companies WHERE name = 'Vertex Robotics'), 'Engineering Hiring Manager', TRUE);

INSERT INTO opportunities (company_id, created_by_user_id, title, opportunity_type, description, compensation_amount, compensation_unit, location, work_mode, vacancies, application_open_at, application_close_at, status, approved_by_user_id) VALUES
((SELECT id FROM companies WHERE name = 'Acme Cloud Systems'), (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Software Development Engineer I', 'FULL_TIME', 'Build resilient microservices, distributed job queues, and high-throughput REST APIs using Java and React.', 16.50, 'LPA', 'Bengaluru', 'HYBRID', 8, '2026-10-01 09:00:00', '2027-03-31 23:59:59', 'APPLICATIONS_OPEN', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu')),
((SELECT id FROM companies WHERE name = 'NovaTech AI'), (SELECT id FROM users WHERE email = 'recruiter.nova@novatech.io'), 'Machine Learning Engineering Intern', 'INTERNSHIP', 'Work with applied ML researchers on NLP pipelines, feature stores, and model evaluation.', 55000.00, 'PER_MONTH', 'Hyderabad', 'ONSITE', 5, '2026-10-10 09:00:00', '2027-04-15 23:59:59', 'APPLICATIONS_OPEN', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu')),
((SELECT id FROM companies WHERE name = 'Acme Cloud Systems'), (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Cloud Site Reliability Engineer', 'FULL_TIME', 'Automate Kubernetes deployments, observability, and incident response tooling.', 14.00, 'LPA', 'Remote / Bengaluru', 'REMOTE', 4, '2026-09-10 09:00:00', '2026-11-30 23:59:59', 'IN_PROGRESS', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu')),
((SELECT id FROM companies WHERE name = 'Vertex Robotics'), (SELECT id FROM users WHERE email = 'recruiter.vertex@vertexrobotics.com'), 'Embedded & Controls Engineer', 'FULL_TIME', 'Develop real-time RTOS firmware and sensor fusion algorithms for warehouse AMRs.', 12.00, 'LPA', 'Pune', 'ONSITE', 3, '2026-12-20 09:00:00', '2027-04-30 23:59:59', 'PENDING_APPROVAL', NULL),
((SELECT id FROM companies WHERE name = 'Acme Cloud Systems'), (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Associate Backend Engineer (2025 Cohort)', 'FULL_TIME', '2025 campus hiring drive for backend systems.', 13.50, 'LPA', 'Bengaluru', 'HYBRID', 6, '2025-08-01 09:00:00', '2025-10-30 23:59:59', 'COMPLETED', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'));

INSERT INTO students (user_id, roll_number, branch_id, batch_id, placement_status, placed_opportunity_id) VALUES
((SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'CS2026-001', (SELECT id FROM branches WHERE code = 'CSE'), (SELECT id FROM academic_batches WHERE graduation_year = 2026), 'IN_PROCESS', NULL),
((SELECT id FROM users WHERE email = 'diya.patel@student.edu'), 'IT2026-014', (SELECT id FROM branches WHERE code = 'IT'), (SELECT id FROM academic_batches WHERE graduation_year = 2026), 'UNPLACED', NULL),
((SELECT id FROM users WHERE email = 'rohan.verma@student.edu'), 'EC2026-022', (SELECT id FROM branches WHERE code = 'ECE'), (SELECT id FROM academic_batches WHERE graduation_year = 2026), 'UNPLACED', NULL),
((SELECT id FROM users WHERE email = 'meera.nair@student.edu'), 'ME2026-009', (SELECT id FROM branches WHERE code = 'MECH'), (SELECT id FROM academic_batches WHERE graduation_year = 2026), 'UNPLACED', NULL),
((SELECT id FROM users WHERE email = 'kabir.singh@student.edu'), 'AI2027-005', (SELECT id FROM branches WHERE code = 'AIML'), (SELECT id FROM academic_batches WHERE graduation_year = 2027), 'UNPLACED', NULL),
((SELECT id FROM users WHERE email = 'isha.rao@student.edu'), 'CS2025-041', (SELECT id FROM branches WHERE code = 'CSE'), (SELECT id FROM academic_batches WHERE graduation_year = 2025), 'PLACED', (SELECT id FROM opportunities WHERE title = 'Associate Backend Engineer (2025 Cohort)')),
((SELECT id FROM users WHERE email = 'varun.joshi@student.edu'), 'IT2025-018', (SELECT id FROM branches WHERE code = 'IT'), (SELECT id FROM academic_batches WHERE graduation_year = 2025), 'PLACED', (SELECT id FROM opportunities WHERE title = 'Associate Backend Engineer (2025 Cohort)'));

INSERT INTO student_academics (student_id, tenth_percentage, twelfth_or_diploma_percentage, cgpa, active_backlogs, total_backlogs, is_verified, verified_by_user_id, verified_at) VALUES
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 93.40, 91.20, 8.75, 0, 0, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-15 10:00:00'),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 88.00, 86.50, 8.10, 0, 1, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-15 10:05:00'),
((SELECT id FROM students WHERE roll_number = 'EC2026-022'), 82.50, 79.00, 6.85, 1, 2, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-15 10:10:00'),
((SELECT id FROM students WHERE roll_number = 'ME2026-009'), NULL, 76.00, NULL, 0, 0, FALSE, NULL, NULL),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 91.00, 89.40, 8.60, 0, 0, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2026-09-16 09:00:00'),
((SELECT id FROM students WHERE roll_number = 'CS2025-041'), 94.00, 92.00, 8.92, 0, 0, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2025-07-20 10:00:00'),
((SELECT id FROM students WHERE roll_number = 'IT2025-018'), 89.50, 87.00, 8.35, 0, 0, TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), '2025-07-20 10:05:00');

INSERT INTO student_skills (student_id, skill_name, proficiency_level, years_experience) VALUES
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'Java', 'ADVANCED', 2.5),
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'Spring Boot', 'ADVANCED', 1.5),
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'React', 'INTERMEDIATE', 1.5),
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'SQL', 'ADVANCED', 2.0),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 'Java', 'INTERMEDIATE', 1.5),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 'Python', 'ADVANCED', 2.0),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 'SQL', 'INTERMEDIATE', 1.5),
((SELECT id FROM students WHERE roll_number = 'EC2026-022'), 'C++', 'INTERMEDIATE', 2.0),
((SELECT id FROM students WHERE roll_number = 'EC2026-022'), 'Embedded C', 'INTERMEDIATE', 1.5),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'Python', 'ADVANCED', 2.5),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'Machine Learning', 'ADVANCED', 1.5),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'SQL', 'INTERMEDIATE', 1.0);

INSERT INTO certifications (student_id, title, issuing_organization, issue_date, credential_url) VALUES
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'AWS Certified Cloud Practitioner', 'Amazon Web Services', '2026-03-10', 'https://aws.amazon.com/verification/demo-1'),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'Deep Learning Specialization', 'Coursera', '2026-05-18', 'https://coursera.org/verify/demo-5');

INSERT INTO projects (student_id, title, description, tech_stack, project_url, start_date, end_date) VALUES
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'Distributed Task Scheduler', 'Built a fault-tolerant job scheduler with Spring Boot, Redis, and MySQL.', 'Java, Spring Boot, MySQL, React', 'https://github.com/aarav/task-scheduler', '2026-01-10', '2026-04-20'),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 'Campus Smart Transit', 'Real-time bus arrival prediction service and student mobile web app.', 'Python, FastAPI, React, PostgreSQL', 'https://github.com/diya/smart-transit', '2026-02-01', '2026-05-15'),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'Resume Skill Extractor NLP', 'Fine-tuned transformer classifier for technical skill extraction.', 'Python, PyTorch, HuggingFace', 'https://github.com/kabir/nlp-extractor', '2026-03-01', '2026-06-30');

INSERT INTO resumes (student_id, title, original_filename, storage_key, mime_type, file_size_bytes, is_primary) VALUES
((SELECT id FROM students WHERE roll_number = 'CS2026-001'), 'Aarav_Sharma_SDE_2026', 'Aarav_Sharma_Resume.pdf', 'seed-aarav-resume.pdf', 'application/pdf', 1024, TRUE),
((SELECT id FROM students WHERE roll_number = 'IT2026-014'), 'Diya_Patel_FullStack', 'Diya_Patel_Resume.pdf', 'seed-diya-resume.pdf', 'application/pdf', 1024, TRUE),
((SELECT id FROM students WHERE roll_number = 'AI2027-005'), 'Kabir_Singh_ML_Intern', 'Kabir_Singh_Resume.pdf', 'seed-kabir-resume.pdf', 'application/pdf', 1024, TRUE);

INSERT INTO eligibility_rules (opportunity_id, min_cgpa, max_active_backlogs, max_total_backlogs, min_tenth_percentage, min_twelfth_or_diploma_percentage, allowed_branches_json, allowed_graduation_years_json, required_skills_json, required_certifications_json, custom_conditions_json, allow_officer_override, rule_version) VALUES
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), 7.50, 0, 2, 75.00, 75.00, '["CSE","IT","AIML"]', '[2026]', '["Java","SQL"]', '[]', '[{"field":"resumeUploaded","operator":"EQUALS","value":true},{"field":"minProjects","operator":"GTE","value":1}]', TRUE, 1),
((SELECT id FROM opportunities WHERE title = 'Machine Learning Engineering Intern'), 7.50, 0, 1, 70.00, 70.00, '["CSE","IT","AIML","ECE"]', '[2027]', '["Python","Machine Learning"]', '[]', '[{"field":"resumeUploaded","operator":"EQUALS","value":true}]', TRUE, 1),
((SELECT id FROM opportunities WHERE title = 'Cloud Site Reliability Engineer'), 7.00, 0, 2, 70.00, 70.00, '["CSE","IT","ECE"]', '[2026]', '["Java","SQL"]', '[]', '[]', TRUE, 1),
((SELECT id FROM opportunities WHERE title = 'Embedded & Controls Engineer'), 7.00, 0, 1, 70.00, 70.00, '["ECE","MECH"]', '[2026]', '["Embedded C"]', '[]', '[]', TRUE, 1),
((SELECT id FROM opportunities WHERE title = 'Associate Backend Engineer (2025 Cohort)'), 7.50, 0, 1, 75.00, 75.00, '["CSE","IT"]', '[2025]', '["Java"]', '[]', '[]', FALSE, 1);

INSERT INTO recruitment_rounds (opportunity_id, round_number, name, round_type, scheduled_date, notes) VALUES
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), 1, 'Online Coding Assessment', 'ASSESSMENT', '2026-12-22 10:00:00', '90-minute DSA & SQL test'),
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), 2, 'Technical Interview I', 'TECHNICAL', '2026-12-26 10:00:00', 'System design & core Java'),
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), 3, 'HR & Leadership Fit', 'HR', '2026-12-28 14:00:00', 'Culture & offer discussion'),
((SELECT id FROM opportunities WHERE title = 'Cloud Site Reliability Engineer'), 1, 'Cloud Architecture Interview', 'TECHNICAL', '2026-12-20 11:00:00', 'Kubernetes and Linux debugging');

INSERT INTO applications (opportunity_id, student_id, resume_id, status, recruiter_notes, officer_remarks, applied_at) VALUES
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), (SELECT id FROM students WHERE roll_number = 'CS2026-001'), (SELECT id FROM resumes WHERE storage_key = 'seed-aarav-resume.pdf'), 'INTERVIEW', 'Strong distributed systems project.', 'Verified academic record.', '2026-11-15 10:30:00'),
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), (SELECT id FROM students WHERE roll_number = 'IT2026-014'), (SELECT id FROM resumes WHERE storage_key = 'seed-diya-resume.pdf'), 'SHORTLISTED', 'Good full-stack profile; advancing to round 2.', 'Eligible per criteria.', '2026-11-16 14:20:00'),
((SELECT id FROM opportunities WHERE title = 'Cloud Site Reliability Engineer'), (SELECT id FROM students WHERE roll_number = 'CS2026-001'), (SELECT id FROM resumes WHERE storage_key = 'seed-aarav-resume.pdf'), 'INTERVIEW', 'Cleared initial screening.', NULL, '2026-11-18 09:45:00');

INSERT INTO application_status_history (application_id, from_status, to_status, changed_by_user_id, remarks, changed_at) VALUES
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Software Development Engineer I'), NULL, 'APPLIED', (SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'Application submitted by student', '2026-11-15 10:30:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Software Development Engineer I'), 'APPLIED', 'SHORTLISTED', (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Shortlisted after resume review', '2026-11-20 11:00:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Software Development Engineer I'), 'SHORTLISTED', 'INTERVIEW', (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), 'Scheduled for Technical Interview I', '2026-12-01 09:00:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'IT2026-014' AND o.title = 'Software Development Engineer I'), NULL, 'APPLIED', (SELECT id FROM users WHERE email = 'diya.patel@student.edu'), 'Application submitted by student', '2026-11-16 14:20:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'IT2026-014' AND o.title = 'Software Development Engineer I'), 'APPLIED', 'SHORTLISTED', (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Shortlisted for upcoming technical round', '2026-12-02 15:00:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Cloud Site Reliability Engineer'), NULL, 'APPLIED', (SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'Application submitted by student', '2026-11-18 09:45:00'),
((SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Cloud Site Reliability Engineer'), 'APPLIED', 'INTERVIEW', (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'Advanced to Cloud Architecture Interview', '2026-12-03 16:00:00');

INSERT INTO interview_schedules (opportunity_id, round_id, title, mode, start_time, end_time, meeting_url, platform_name, venue, building, room_number, status, reschedule_count, created_by_user_id) VALUES
((SELECT id FROM opportunities WHERE title = 'Software Development Engineer I'), (SELECT r.id FROM recruitment_rounds r JOIN opportunities o ON r.opportunity_id = o.id WHERE o.title = 'Software Development Engineer I' AND r.round_number = 2), 'Acme SDE-I Technical Interview - Aarav Sharma', 'ONLINE', '2026-12-26 10:00:00', '2026-12-26 11:00:00', 'https://meet.acme.example.com/sde1-aarav', 'Google Meet', NULL, NULL, NULL, 'SCHEDULED', 0, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu')),
((SELECT id FROM opportunities WHERE title = 'Cloud Site Reliability Engineer'), (SELECT r.id FROM recruitment_rounds r JOIN opportunities o ON r.opportunity_id = o.id WHERE o.title = 'Cloud Site Reliability Engineer' AND r.round_number = 1), 'Acme Cloud SRE Architecture Round - Aarav Sharma', 'HYBRID', '2026-12-27 11:00:00', '2026-12-27 12:00:00', 'https://meet.acme.example.com/sre-aarav', 'Zoom', 'Placement Cell Block', 'Academic Block C', 'CR-204', 'SCHEDULED', 0, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'));

INSERT INTO interview_participants (interview_id, user_id, participant_role, application_id, attendance_status) VALUES
((SELECT id FROM interview_schedules WHERE title = 'Acme SDE-I Technical Interview - Aarav Sharma'), (SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'CANDIDATE', (SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Software Development Engineer I'), 'CONFIRMED'),
((SELECT id FROM interview_schedules WHERE title = 'Acme SDE-I Technical Interview - Aarav Sharma'), (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'INTERVIEWER', NULL, 'CONFIRMED'),
((SELECT id FROM interview_schedules WHERE title = 'Acme Cloud SRE Architecture Round - Aarav Sharma'), (SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'CANDIDATE', (SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'CS2026-001' AND o.title = 'Cloud Site Reliability Engineer'), 'INVITED'),
((SELECT id FROM interview_schedules WHERE title = 'Acme Cloud SRE Architecture Round - Aarav Sharma'), (SELECT id FROM users WHERE email = 'recruiter.acme@acme.com'), 'INTERVIEWER', NULL, 'CONFIRMED');

INSERT INTO notifications (user_id, title, message, notification_type, reference_entity, reference_id, is_read) VALUES
((SELECT id FROM users WHERE email = 'aarav.sharma@student.edu'), 'Interview Scheduled: Acme Cloud Systems', 'Your Technical Interview I for Software Development Engineer I is scheduled on 2026-12-26 at 10:00.', 'INTERVIEW_SCHEDULED', 'INTERVIEW', (SELECT id FROM interview_schedules WHERE title = 'Acme SDE-I Technical Interview - Aarav Sharma'), FALSE),
((SELECT id FROM users WHERE email = 'diya.patel@student.edu'), 'Application Shortlisted', 'You have been shortlisted for Software Development Engineer I at Acme Cloud Systems.', 'APPLICATION_STATUS', 'APPLICATION', (SELECT a.id FROM applications a JOIN students s ON a.student_id = s.id JOIN opportunities o ON a.opportunity_id = o.id WHERE s.roll_number = 'IT2026-014' AND o.title = 'Software Development Engineer I'), FALSE),
((SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), 'New Company Pending Verification', 'Vertex Robotics is awaiting verification before their drives can be published.', 'COMPANY_VERIFICATION', 'COMPANY', (SELECT id FROM companies WHERE name = 'Vertex Robotics'), FALSE);

INSERT INTO announcements (title, content, target_role, is_pinned, created_by_user_id) VALUES
('Winter 2026 Placement Season Guidelines', 'Students must verify their academic CGPA and upload an updated primary PDF resume before applying to Tier-1 drives.', 'STUDENT', TRUE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu')),
('Acme Cloud Systems Pre-Placement Talk', 'Pre-placement talk is scheduled on Dec 19 at 4:00 PM in Auditorium A. All eligible CSE/IT/AIML students are invited.', NULL, FALSE, (SELECT id FROM users WHERE email = 'tpo@campusplace.edu'));

INSERT INTO platform_settings (setting_key, setting_value, description) VALUES
('institution_name', 'National Institute of Technology & Engineering', 'Display name of the institution'),
('institution_timezone', 'Asia/Kolkata', 'Default institutional timezone'),
('max_resume_size_mb', '5', 'Maximum allowed PDF resume upload size in MB'),
('single_offer_policy_enabled', 'true', 'Restricts already-placed students from applying unless dream offer applies'),
('dream_offer_ctc_multiplier', '1.5', 'Minimum CTC multiplier required to qualify for a dream offer upgrade'),
('reschedule_notice_hours', '12', 'Recommended minimum notice hours before rescheduling an interview');

INSERT INTO audit_logs (actor_user_id, actor_email, action, entity_type, entity_id, before_summary, after_summary, ip_address, request_uri) VALUES
((SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), 'tpo@campusplace.edu', 'COMPANY_VERIFIED', 'COMPANY', '1', 'status=PENDING_VERIFICATION', 'status=VERIFIED', '127.0.0.1', '/api/companies/1/verify'),
((SELECT id FROM users WHERE email = 'tpo@campusplace.edu'), 'tpo@campusplace.edu', 'OPPORTUNITY_PUBLISHED', 'OPPORTUNITY', '1', 'status=PENDING_APPROVAL', 'status=APPLICATIONS_OPEN', '127.0.0.1', '/api/opportunities/1/status');
