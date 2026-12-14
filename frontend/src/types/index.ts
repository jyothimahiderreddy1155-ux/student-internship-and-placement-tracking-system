export type RoleName = 'ADMIN' | 'PLACEMENT_OFFICER' | 'STUDENT' | 'RECRUITER';

export type PlacementStatus = 'UNPLACED' | 'IN_PROCESS' | 'PLACED' | 'OPTED_OUT';

export type CompanyVerificationStatus = 'PENDING_VERIFICATION' | 'VERIFIED' | 'SUSPENDED';

export type OpportunityType = 'INTERNSHIP' | 'FULL_TIME';
export type CompensationUnit = 'LPA' | 'PER_MONTH' | 'PER_ANNUM';
export type WorkMode = 'ONSITE' | 'HYBRID' | 'REMOTE';
export type OpportunityStatus =
  | 'DRAFT'
  | 'PENDING_APPROVAL'
  | 'PUBLISHED'
  | 'APPLICATIONS_OPEN'
  | 'APPLICATIONS_CLOSED'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED';

export type EligibilityStatus = 'ELIGIBLE' | 'INELIGIBLE' | 'NEEDS_INFO';

export type ApplicationStatus =
  | 'APPLIED'
  | 'UNDER_REVIEW'
  | 'SHORTLISTED'
  | 'ASSESSMENT'
  | 'INTERVIEW'
  | 'SELECTED'
  | 'OFFER_ACCEPTED'
  | 'OFFER_DECLINED'
  | 'REJECTED'
  | 'WITHDRAWN';

export type RoundType = 'ASSESSMENT' | 'TECHNICAL' | 'HR' | 'GROUP_DISCUSSION' | 'FINAL';
export type InterviewMode = 'ONLINE' | 'OFFLINE' | 'HYBRID';
export type InterviewStatus = 'SCHEDULED' | 'RESCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  phone?: string;
  role: RoleName;
  isActive: boolean;
  studentId?: number;
  recruiterId?: number;
  companyId?: number;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: UserSummary;
}

export interface Department {
  id: number;
  code: string;
  name: string;
}

export interface Branch {
  id: number;
  department: Department;
  code: string;
  name: string;
  degreeType: string;
}

export interface AcademicBatch {
  id: number;
  graduationYear: number;
  label: string;
  isActive: boolean;
}

export interface Company {
  id: number;
  name: string;
  industry?: string;
  website?: string;
  headquarters?: string;
  description?: string;
  verificationStatus: CompanyVerificationStatus;
  verifiedAt?: string;
}

export interface CustomCondition {
  field: string;
  operator: string;
  value: string | number | boolean;
}

export interface EligibilityRuleDto {
  minCgpa?: number | null;
  maxActiveBacklogs?: number | null;
  maxTotalBacklogs?: number | null;
  minTenthPercentage?: number | null;
  minTwelfthOrDiplomaPercentage?: number | null;
  allowedBranches: string[];
  allowedGraduationYears: number[];
  requiredSkills: string[];
  requiredCertifications: string[];
  customConditions: CustomCondition[];
  allowOfficerOverride: boolean;
  ruleVersion?: number;
}

export interface EligibilityEvaluationDto {
  id: number;
  opportunityId: number;
  opportunityTitle: string;
  studentId: number;
  studentName: string;
  rollNumber: string;
  branchCode: string;
  graduationYear: number;
  cgpa?: number;
  status: EligibilityStatus;
  isOverridden: boolean;
  overrideReason?: string;
  overriddenByName?: string;
  ruleVersion: number;
  evaluatedAt: string;
  satisfiedCriteria: string[];
  failedCriteria: string[];
  missingFields: string[];
}

export interface RoundDto {
  id?: number;
  roundNumber: number;
  name: string;
  roundType: RoundType;
  scheduledDate?: string;
  notes?: string;
}

export interface SkillGapSummary {
  totalRequiredSkills: number;
  matchedSkillsCount: number;
  matchedSkills: string[];
  missingSkills: string[];
  readinessPercent: number;
  note: string;
}

export interface OpportunityResponse {
  id: number;
  companyId: number;
  companyName: string;
  companyVerificationStatus: CompanyVerificationStatus;
  title: string;
  opportunityType: OpportunityType;
  description?: string;
  compensationAmount?: number;
  compensationUnit: CompensationUnit;
  location?: string;
  workMode: WorkMode;
  vacancies: number;
  applicationOpenAt?: string;
  applicationCloseAt?: string;
  status: OpportunityStatus;
  cancellationReason?: string;
  createdAt: string;
  eligibilityRule?: EligibilityRuleDto;
  rounds: RoundDto[];
  myEligibility?: EligibilityEvaluationDto;
  applicationCount: number;
  alreadyApplied?: boolean;
  skillGap?: SkillGapSummary;
}

export interface StatusHistoryDto {
  id: number;
  fromStatus?: ApplicationStatus;
  toStatus: ApplicationStatus;
  changedByName: string;
  remarks?: string;
  changedAt: string;
}

export interface ApplicationResponse {
  id: number;
  opportunityId: number;
  opportunityTitle: string;
  companyName: string;
  studentId: number;
  studentUserId: number;
  studentName: string;
  studentEmail: string;
  rollNumber: string;
  branchCode: string;
  graduationYear: number;
  cgpa?: number;
  resumeId: number;
  resumeTitle: string;
  resumeFilename: string;
  status: ApplicationStatus;
  recruiterNotes?: string;
  officerRemarks?: string;
  appliedAt: string;
  updatedAt: string;
  history: StatusHistoryDto[];
}

export interface StudentProfileResponse {
  id: number;
  userId: number;
  email: string;
  fullName: string;
  phone?: string;
  rollNumber: string;
  branchId: number;
  branchCode: string;
  branchName: string;
  batchId: number;
  graduationYear: number;
  batchLabel: string;
  placementStatus: PlacementStatus;
  placedCompanyName?: string;
  placedOpportunityTitle?: string;
  profileCompletionPercent: number;
  academics?: {
    tenthPercentage?: number;
    twelfthOrDiplomaPercentage?: number;
    cgpa?: number;
    activeBacklogs?: number;
    totalBacklogs?: number;
    isVerified: boolean;
    verifiedAt?: string;
  };
  skills: { id: number; skillName: string; proficiencyLevel: string; yearsExperience: number }[];
  certifications: { id: number; title: string; issuingOrganization: string; issueDate?: string; credentialUrl?: string }[];
  projects: { id: number; title: string; description?: string; techStack?: string; projectUrl?: string }[];
  resumes: { id: number; title: string; originalFilename: string; fileSizeBytes: number; isPrimary: boolean; uploadedAt: string }[];
}

export interface ParticipantDto {
  userId: number;
  fullName: string;
  email: string;
  participantRole: 'CANDIDATE' | 'INTERVIEWER' | 'OBSERVER';
  applicationId?: number;
  attendanceStatus: string;
}

export interface FeedbackDto {
  id: number;
  interviewId: number;
  applicationId: number;
  candidateName: string;
  interviewerName: string;
  technicalScore?: number;
  communicationScore?: number;
  problemSolvingScore?: number;
  overallRating: number;
  recommendation: string;
  comments?: string;
  submittedAt: string;
}

export interface InterviewResponse {
  id: number;
  opportunityId: number;
  opportunityTitle: string;
  companyName: string;
  roundId?: number;
  roundName?: string;
  title: string;
  mode: InterviewMode;
  startTime: string;
  endTime: string;
  meetingUrl?: string;
  platformName?: string;
  venue?: string;
  building?: string;
  roomNumber?: string;
  status: InterviewStatus;
  rescheduleCount: number;
  cancellationReason?: string;
  participants: ParticipantDto[];
  feedback: FeedbackDto[];
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  notificationType: string;
  referenceEntity?: string;
  referenceId?: number;
  isRead: boolean;
  readAt?: string;
  createdAt: string;
}

export interface AnnouncementItem {
  id: number;
  title: string;
  content: string;
  targetRole?: string;
  targetBranch?: Branch;
  targetBatch?: AcademicBatch;
  isPinned: boolean;
  createdBy: { fullName: string };
  createdAt: string;
}

export interface DashboardSummary {
  totalStudents: number;
  totalCompanies: number;
  verifiedCompanies: number;
  activeUsers: number;
  totalOpportunities: number;
  openPlacementDrives: number;
  openInternships: number;
  totalApplications: number;
  shortlistedCount: number;
  selectedCount: number;
  placedStudents: number;
  upcomingInterviews: number;
  eligibleOpportunitiesCount: number;
  ineligibleOpportunitiesCount: number;
  needsInfoOpportunitiesCount: number;
  averageCtcLpa: number;
  highestCtcLpa: number;
  overallPlacementPercent: number;
  historicalEstimateDisclaimer: string;
  branchStats: {
    branchCode: string;
    branchName: string;
    totalStudents: number;
    placedStudents: number;
    placementRatePercent: number;
    estimateNote: string;
  }[];
  companyStats: {
    companyName: string;
    opportunitiesCount: number;
    applicationsCount: number;
    shortlistedCount: number;
    selectedCount: number;
  }[];
  applicationFunnel: { status: string; count: number }[];
}

export interface DataQualityIssue {
  studentId: number;
  rollNumber: string;
  studentName: string;
  branchCode: string;
  issues: string[];
}

export interface AuditLogItem {
  id: number;
  actorEmail: string;
  action: string;
  entityType: string;
  entityId: string;
  beforeSummary?: string;
  afterSummary?: string;
  ipAddress?: string;
  requestUri?: string;
  createdAt: string;
}

export interface PlatformSettingItem {
  settingKey: string;
  settingValue: string;
  description?: string;
  updatedAt: string;
}
