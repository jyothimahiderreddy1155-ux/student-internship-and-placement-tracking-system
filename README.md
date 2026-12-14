# CampusPlace — Student Internship & Placement Tracking System

A full-stack, production-grade **Student Internship and Placement Tracking System** featuring a **Server-Side Automated Eligibility Engine** and a **Conflict-Free Automated Interview Scheduling Engine**.

## Architecture

- **Frontend:** React 18, TypeScript (strict), Tailwind CSS, React Router v6, Recharts, Axios (JWT + auto-refresh interceptors)
- **Backend:** Java 17+, Spring Boot 3.4, Spring Security + JWT (`jjwt`), Spring Data JPA, Flyway migrations, Spring Validation, Spring Mail, SpringDoc OpenAPI, Spring Actuator
- **Database:** MySQL 8.x (InnoDB, `utf8mb4`), normalized schema (`V1__init_schema.sql`) and seed dataset (`V2__seed_data.sql`)
- **Containerization:** Docker & Docker Compose (`mysql`, `backend`, `frontend` Nginx proxy)

## Key Implemented Features

1. **Role-Based Access Control (`ADMIN`, `PLACEMENT_OFFICER`, `STUDENT`, `RECRUITER`)**
   - Enforced on backend via Spring Security + `@PreAuthorize` and on frontend via `ProtectedRoute` & role-aware navigation.
2. **Automated Server-Side Eligibility Engine (`EligibilityEngineService`)**
   - Evaluates CGPA, active/total backlogs, 10th/12th/diploma %, allowed branches, allowed graduation years, required skills, required certifications, and extensible `custom_conditions_json` (`resumeUploaded`, `minProjects`, `minCertifications`, `academicVerified`, `cgpa`, `placementStatus`).
   - Distinguishes `ELIGIBLE`, `INELIGIBLE` (exact failed rules), and `NEEDS_INFO` (missing profile attributes).
   - Auto-recalculates when student academics/skills/projects/certifications/resumes or opportunity rules change.
   - Supports **Placement Officer Overrides** with mandatory justification, persisted in `eligibility_evaluations` and `audit_logs`.
   - Application Guard rejects ineligible/outside-window/duplicate/single-offer-restricted submissions.
3. **Conflict-Free Automated Interview Scheduling (`InterviewSchedulingService`)**
   - Supports `ONLINE` (validated URL), `OFFLINE` (venue/building/room), and `HYBRID` modes, individual or group interviews.
   - Checks active schedules (`SCHEDULED`, `RESCHEDULED`, `IN_PROGRESS`) and `interviewer_availability` blocks for both interviewers and candidates across all drives.
   - Deterministic `autoSchedule` assigns earliest conflict-free slots balanced across interviewers with fewest daily interviews, and reports exact conflict reasons for unscheduled candidates.
   - Supports rescheduling (tracks `reschedule_count`), cancellation (frees slots immediately), and structured interview feedback.
4. **PDF Resume Management & Secure Storage**
   - Validates `application/pdf` + `%PDF-` magic header bytes + configurable max size (`platform_settings`).
   - Stores files via `LocalFileStorageService` with UUID keys and strict download authorization.
5. **Analytics, Skill-Gap Readiness, Data Quality & Exports**
   - Live SQL-backed dashboards for all 4 roles, explicit historical placement estimate disclaimer, data quality checks, and CSV / print-ready reports.

## Demo Accounts (Password: `Password@123`)

| Role | Email | Notes |
| --- | --- | --- |
| `ADMIN` | `admin@campusplace.edu` | Full user, master academic data, settings & audit control |
| `PLACEMENT_OFFICER` | `tpo@campusplace.edu` | Company verification, drive approval, overrides, scheduling, reports |
| `STUDENT` | `aarav.sharma@student.edu` | Eligible CSE 2026 student with verified academics & resume |
| `STUDENT` | `rohan.verma@student.edu` | Ineligible sample (CGPA 6.85, 1 active backlog) |
| `STUDENT` | `meera.nair@student.edu` | Missing academic fields (`NEEDS_INFO` demonstration) |
| `RECRUITER` | `recruiter.acme@acme.com` | Acme Cloud Systems recruiter |

## Running Locally

### Option 1: Docker Compose
```bash
cp .env.example .env
docker compose up --build
```
- Frontend: http://localhost:3000
- Backend API & Swagger UI: http://localhost:8080/swagger-ui.html

### Option 2: Local Dev (MySQL + Maven + Vite)
1. Create MySQL database `campusplace_db` and configure `.env` or environment variables (`MYSQL_HOST`, `MYSQL_USER`, `MYSQL_PASSWORD`).
2. Start backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Start frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## Running Automated Tests
Backend integration tests run against Flyway + Hibernate `validate` on H2 (`MODE=MySQL`):
```bash
cd backend
mvn test
```
Frontend TypeScript & production bundle verification:
```bash
cd frontend
npm run lint
npm run build
```
