import React, { useCallback, useEffect, useState } from 'react';
import {
  Briefcase,
  Plus,
  CheckCircle2,
  XCircle,
  AlertTriangle,
  ShieldAlert,
  Sparkles,
  Download,
  SlidersHorizontal,
} from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import {
  Company,
  CompensationUnit,
  EligibilityEvaluationDto,
  EligibilityRuleDto,
  OpportunityResponse,
  OpportunityStatus,
  OpportunityType,
  StudentProfileResponse,
  WorkMode,
} from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { EmptyState } from '../components/EmptyState';
import { LoadingCards } from '../components/Skeleton';

export const OpportunitiesPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [opportunities, setOpportunities] = useState<OpportunityResponse[]>([]);
  const [companies, setCompanies] = useState<Company[]>([]);
  const [studentProfile, setStudentProfile] = useState<StudentProfileResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [filterType, setFilterType] = useState<string>('ALL');
  const [search, setSearch] = useState('');

  const [selectedOpp, setSelectedOpp] = useState<OpportunityResponse | null>(null);
  const [evaluations, setEvaluations] = useState<EligibilityEvaluationDto[]>([]);
  const [overrideTarget, setOverrideTarget] = useState<EligibilityEvaluationDto | null>(null);
  const [overrideReason, setOverrideReason] = useState('');

  const [applyOpp, setApplyOpp] = useState<OpportunityResponse | null>(null);
  const [selectedResumeId, setSelectedResumeId] = useState<number | ''>('');
  const [applying, setApplying] = useState(false);

  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [companyId, setCompanyId] = useState<number | ''>('');
  const [title, setTitle] = useState('');
  const [opportunityType, setOpportunityType] = useState<OpportunityType>('FULL_TIME');
  const [description, setDescription] = useState('');
  const [compensationAmount, setCompensationAmount] = useState('12');
  const [compensationUnit, setCompensationUnit] = useState<CompensationUnit>('LPA');
  const [location, setLocation] = useState('Bengaluru');
  const [workMode, setWorkMode] = useState<WorkMode>('HYBRID');
  const [vacancies, setVacancies] = useState(5);
  const [openAt, setOpenAt] = useState('');
  const [closeAt, setCloseAt] = useState('');
  const [submitForApproval, setSubmitForApproval] = useState(true);

  const [minCgpa, setMinCgpa] = useState('7.0');
  const [maxActiveBacklogs, setMaxActiveBacklogs] = useState('0');
  const [maxTotalBacklogs, setMaxTotalBacklogs] = useState('2');
  const [minTenth, setMinTenth] = useState('70');
  const [minTwelfth, setMinTwelfth] = useState('70');
  const [allowedBranchesStr, setAllowedBranchesStr] = useState('CSE,IT,AIML');
  const [allowedYearsStr, setAllowedYearsStr] = useState('2026');
  const [requiredSkillsStr, setRequiredSkillsStr] = useState('Java,SQL');
  const [requireResume, setRequireResume] = useState(true);
  const [allowOverride, setAllowOverride] = useState(true);

  const canManage = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN' || user?.role === 'RECRUITER';
  const isOfficerOrAdmin = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN';

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const oppRes = await apiClient.get<OpportunityResponse[]>('/opportunities');
      setOpportunities(oppRes.data);
      if (canManage) {
        const compRes = await apiClient.get<Company[]>('/companies');
        setCompanies(compRes.data);
        if (compRes.data.length && !companyId) setCompanyId(compRes.data[0].id);
      }
      if (user?.role === 'STUDENT') {
        const prof = await apiClient.get<StudentProfileResponse>('/students/me');
        setStudentProfile(prof.data);
        const primary = prof.data.resumes.find((r) => r.isPrimary) || prof.data.resumes[0];
        if (primary) setSelectedResumeId(primary.id);
      }
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [canManage, companyId, showToast, user?.role]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const openInspector = async (opp: OpportunityResponse) => {
    setSelectedOpp(opp);
    if (canManage) {
      try {
        const res = await apiClient.get<EligibilityEvaluationDto[]>(`/opportunities/${opp.id}/eligibility`);
        setEvaluations(res.data);
      } catch (err) {
        showToast(getApiErrorMessage(err), 'error');
      }
    }
  };

  const handleApply = async () => {
    if (!applyOpp) return;
    setApplying(true);
    try {
      await apiClient.post('/applications', {
        opportunityId: applyOpp.id,
        resumeId: selectedResumeId || undefined,
      });
      showToast('Application sent!', 'success');
      setApplyOpp(null);
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setApplying(false);
    }
  };

  const handleTransition = async (oppId: number, targetStatus: OpportunityStatus) => {
    let reason: string | undefined;
    if (targetStatus === 'CANCELLED') {
      const input = window.prompt('Why are you cancelling this job?');
      if (!input) return;
      reason = input;
    }
    try {
      await apiClient.patch(`/opportunities/${oppId}/status`, { targetStatus, reason });
      showToast('Job status updated', 'success');
      await loadData();
      if (selectedOpp?.id === oppId) {
        const updated = await apiClient.get<OpportunityResponse>(`/opportunities/${oppId}`);
        setSelectedOpp(updated.data);
      }
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleOverride = async () => {
    if (!selectedOpp || !overrideTarget) return;
    if (!overrideReason.trim()) {
      showToast('Please write a reason for giving special approval', 'error');
      return;
    }
    try {
      await apiClient.post(`/opportunities/${selectedOpp.id}/eligibility/${overrideTarget.studentId}/override`, {
        reason: overrideReason,
      });
      showToast(`Special approval granted for ${overrideTarget.studentName}`, 'success');
      setOverrideTarget(null);
      setOverrideReason('');
      await openInspector(selectedOpp);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const openCreateModal = () => {
    setEditingId(null);
    setTitle('');
    setDescription('');
    setShowForm(true);
  };

  const openEditModal = (opp: OpportunityResponse) => {
    setEditingId(opp.id);
    setCompanyId(opp.companyId);
    setTitle(opp.title);
    setOpportunityType(opp.opportunityType);
    setDescription(opp.description || '');
    setCompensationAmount(opp.compensationAmount ? String(opp.compensationAmount) : '');
    setCompensationUnit(opp.compensationUnit);
    setLocation(opp.location || '');
    setWorkMode(opp.workMode);
    setVacancies(opp.vacancies);
    setOpenAt(opp.applicationOpenAt ? opp.applicationOpenAt.slice(0, 16) : '');
    setCloseAt(opp.applicationCloseAt ? opp.applicationCloseAt.slice(0, 16) : '');
    const r = opp.eligibilityRule;
    if (r) {
      setMinCgpa(r.minCgpa != null ? String(r.minCgpa) : '');
      setMaxActiveBacklogs(r.maxActiveBacklogs != null ? String(r.maxActiveBacklogs) : '');
      setMaxTotalBacklogs(r.maxTotalBacklogs != null ? String(r.maxTotalBacklogs) : '');
      setMinTenth(r.minTenthPercentage != null ? String(r.minTenthPercentage) : '');
      setMinTwelfth(r.minTwelfthOrDiplomaPercentage != null ? String(r.minTwelfthOrDiplomaPercentage) : '');
      setAllowedBranchesStr((r.allowedBranches || []).join(','));
      setAllowedYearsStr((r.allowedGraduationYears || []).join(','));
      setRequiredSkillsStr((r.requiredSkills || []).join(','));
      setAllowOverride(r.allowOfficerOverride ?? true);
    }
    setShowForm(true);
  };

  const handleSaveOpportunity = async (e: React.FormEvent) => {
    e.preventDefault();
    const rule: EligibilityRuleDto = {
      minCgpa: minCgpa ? Number(minCgpa) : null,
      maxActiveBacklogs: maxActiveBacklogs !== '' ? Number(maxActiveBacklogs) : null,
      maxTotalBacklogs: maxTotalBacklogs !== '' ? Number(maxTotalBacklogs) : null,
      minTenthPercentage: minTenth ? Number(minTenth) : null,
      minTwelfthOrDiplomaPercentage: minTwelfth ? Number(minTwelfth) : null,
      allowedBranches: allowedBranchesStr.split(',').map((s) => s.trim()).filter(Boolean),
      allowedGraduationYears: allowedYearsStr.split(',').map((s) => Number(s.trim())).filter((n) => !Number.isNaN(n) && n > 0),
      requiredSkills: requiredSkillsStr.split(',').map((s) => s.trim()).filter(Boolean),
      requiredCertifications: [],
      customConditions: requireResume ? [{ field: 'resumeUploaded', operator: 'EQUALS', value: true }] : [],
      allowOfficerOverride: allowOverride,
    };

    const payload = {
      companyId: user?.role === 'RECRUITER' ? user.companyId : Number(companyId),
      title,
      opportunityType,
      description,
      compensationAmount: compensationAmount ? Number(compensationAmount) : null,
      compensationUnit,
      location,
      workMode,
      vacancies: Number(vacancies),
      applicationOpenAt: openAt ? `${openAt}:00` : null,
      applicationCloseAt: closeAt ? `${closeAt}:00` : null,
      eligibilityRule: rule,
      submitForApproval,
    };

    try {
      if (editingId) {
        await apiClient.put(`/opportunities/${editingId}`, payload);
        showToast('Job updated', 'success');
      } else {
        await apiClient.post('/opportunities', payload);
        showToast('Job created!', 'success');
      }
      setShowForm(false);
      await loadData();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const exportEligibilityCsv = async (oppId: number) => {
    try {
      const res = await apiClient.get(`/exports/opportunities/${oppId}/eligibility.csv`, { responseType: 'blob' });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = `qualified_students_job_${oppId}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const filtered = opportunities.filter((o) => {
    if (filterType !== 'ALL' && o.opportunityType !== filterType) return false;
    if (search && !`${o.title} ${o.companyName} ${o.location || ''}`.toLowerCase().includes(search.toLowerCase())) {
      return false;
    }
    return true;
  });

  const formatPay = (amount?: number, unit?: CompensationUnit) => {
    if (!amount) return 'To be decided';
    if (unit === 'LPA') return `${amount} Lakhs / year`;
    if (unit === 'PER_MONTH') return `${amount} / month`;
    return `${amount} / year`;
  };

  const FIELD_LABELS: Record<string, string> = {
    cgpa: 'College CGPA',
    tenthPercentage: '10th Marks',
    twelfthOrDiplomaPercentage: '12th / Diploma Marks',
    activeBacklogs: 'Current Backlogs',
    totalBacklogs: 'Past Backlogs',
  };

  const formatMissing = (fields: string[]) => fields.map((f) => FIELD_LABELS[f] || f).join(', ');

  if (loading) return <LoadingCards count={4} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Jobs &amp; Internships</h1>
          <p className="text-sm text-slate-500">
            {user?.role === 'STUDENT'
              ? 'See which jobs you qualify for based on your marks, skills, and resume.'
              : 'Post jobs, set mark & skill requirements, and see which students qualify.'}
          </p>
        </div>
        {canManage && (
          <button
            onClick={openCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-semibold"
          >
            <Plus className="w-4 h-4" />
            Add New Job
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="flex flex-col sm:flex-row gap-3 bg-white p-4 rounded-2xl border border-slate-200">
        <input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search job title, company, or city..."
          className="flex-1 px-3.5 py-2 rounded-xl border border-slate-300 text-sm outline-none focus:ring-2 focus:ring-indigo-500"
        />
        <select
          value={filterType}
          onChange={(e) => setFilterType(e.target.value)}
          className="px-3.5 py-2 rounded-xl border border-slate-300 text-sm bg-white"
        >
          <option value="ALL">All Jobs &amp; Internships</option>
          <option value="FULL_TIME">Full-Time Jobs Only</option>
          <option value="INTERNSHIP">Internships Only</option>
        </select>
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          title="No jobs found"
          description="Try clearing your search box or changing the filter."
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
          {filtered.map((opp) => (
            <div key={opp.id} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm flex flex-col justify-between">
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="text-xs font-bold uppercase tracking-wider text-indigo-600">
                        {opp.companyName}
                      </span>
                      <StatusBadge status={opp.status} />
                      <StatusBadge status={opp.opportunityType} />
                    </div>
                    <h3 className="text-lg font-bold text-slate-900 mt-1.5">{opp.title}</h3>
                  </div>
                  {opp.myEligibility && <StatusBadge status={opp.myEligibility.status} />}
                </div>

                <p className="text-sm text-slate-600 mt-2 line-clamp-2">{opp.description}</p>

                <div className="mt-4 grid grid-cols-1 sm:grid-cols-3 gap-2 text-xs text-slate-600 bg-slate-50 rounded-xl p-3">
                  <div>
                    <span className="font-semibold text-slate-800">Pay:</span>{' '}
                    {formatPay(opp.compensationAmount, opp.compensationUnit)}
                  </div>
                  <div>
                    <span className="font-semibold text-slate-800">Work:</span> {opp.workMode.toLowerCase()} ({opp.location || 'Campus'})
                  </div>
                  <div>
                    <span className="font-semibold text-slate-800">Openings:</span> {opp.vacancies} ({opp.applicationCount} applied)
                  </div>
                </div>

                {/* Plain-language Qualification Summary for Student */}
                {opp.myEligibility && (
                  <div className="mt-4 rounded-xl border border-slate-200 p-3.5 text-xs space-y-1.5">
                    <div className="flex items-center justify-between font-semibold text-slate-800">
                      <span>Why you do or don&apos;t qualify</span>
                      {opp.myEligibility.isOverridden && (
                        <span className="text-indigo-600">Special Approval Given</span>
                      )}
                    </div>
                    {opp.myEligibility.failedCriteria.map((f, i) => (
                      <div key={i} className="flex items-start gap-1.5 text-rose-700">
                        <XCircle className="w-3.5 h-3.5 shrink-0 mt-0.5" />
                        <span>{f}</span>
                      </div>
                    ))}
                    {opp.myEligibility.missingFields.length > 0 && (
                      <div className="flex items-start gap-1.5 text-amber-700">
                        <AlertTriangle className="w-3.5 h-3.5 shrink-0 mt-0.5" />
                        <span>Please add in My Profile: {formatMissing(opp.myEligibility.missingFields)}</span>
                      </div>
                    )}
                    {opp.myEligibility.satisfiedCriteria.slice(0, 2).map((s, i) => (
                      <div key={i} className="flex items-start gap-1.5 text-emerald-700">
                        <CheckCircle2 className="w-3.5 h-3.5 shrink-0 mt-0.5" />
                        <span>{s}</span>
                      </div>
                    ))}
                    {opp.skillGap && opp.skillGap.totalRequiredSkills > 0 && (
                      <div className="pt-2 border-t border-slate-100 flex items-center justify-between text-slate-700">
                        <span className="flex items-center gap-1 font-medium">
                          <Sparkles className="w-3.5 h-3.5 text-indigo-600" />
                          Skills Match: {opp.skillGap.readinessPercent}%
                        </span>
                        {opp.skillGap.missingSkills.length > 0 && (
                          <span className="text-slate-500">Learn: {opp.skillGap.missingSkills.join(', ')}</span>
                        )}
                      </div>
                    )}
                  </div>
                )}
              </div>

              <div className="mt-5 pt-4 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
                <button
                  onClick={() => openInspector(opp)}
                  className="text-xs font-semibold text-indigo-600 hover:text-indigo-700 flex items-center gap-1"
                >
                  <SlidersHorizontal className="w-3.5 h-3.5" />
                  {canManage ? 'See Who Qualifies' : 'See Requirements'}
                </button>

                <div className="flex flex-wrap gap-2">
                  {user?.role === 'STUDENT' && (
                    opp.alreadyApplied ? (
                      <span className="px-3 py-1.5 rounded-lg bg-slate-100 text-slate-600 text-xs font-semibold">
                        Applied
                      </span>
                    ) : (
                      <button
                        disabled={
                          opp.myEligibility?.status !== 'ELIGIBLE' ||
                          (opp.status !== 'APPLICATIONS_OPEN' && opp.status !== 'PUBLISHED')
                        }
                        onClick={() => setApplyOpp(opp)}
                        className="px-4 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold disabled:opacity-40 disabled:cursor-not-allowed"
                      >
                        Apply Now
                      </button>
                    )
                  )}

                  {canManage && (
                    <button
                      onClick={() => openEditModal(opp)}
                      className="px-3 py-1.5 rounded-lg border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700"
                    >
                      Edit
                    </button>
                  )}

                  {isOfficerOrAdmin && opp.status === 'PENDING_APPROVAL' && (
                    <button
                      onClick={() => handleTransition(opp.id, 'APPLICATIONS_OPEN')}
                      className="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold"
                    >
                      Approve &amp; Open
                    </button>
                  )}
                  {isOfficerOrAdmin && opp.status === 'APPLICATIONS_OPEN' && (
                    <button
                      onClick={() => handleTransition(opp.id, 'APPLICATIONS_CLOSED')}
                      className="px-3 py-1.5 rounded-lg bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold"
                    >
                      Close Applications
                    </button>
                  )}
                  {isOfficerOrAdmin && opp.status === 'APPLICATIONS_CLOSED' && (
                    <button
                      onClick={() => handleTransition(opp.id, 'IN_PROGRESS')}
                      className="px-3 py-1.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
                    >
                      Start Interviews
                    </button>
                  )}
                  {isOfficerOrAdmin && opp.status === 'IN_PROGRESS' && (
                    <button
                      onClick={() => handleTransition(opp.id, 'COMPLETED')}
                      className="px-3 py-1.5 rounded-lg bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-semibold"
                    >
                      Finish Hiring
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Apply Modal */}
      {applyOpp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Apply for {applyOpp.title}</h3>
            <p className="text-xs text-slate-500 mt-1">{applyOpp.companyName}</p>
            <div className="mt-4">
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Choose Resume to Send</label>
              {studentProfile && studentProfile.resumes.length > 0 ? (
                <select
                  value={selectedResumeId}
                  onChange={(e) => setSelectedResumeId(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
                >
                  {studentProfile.resumes.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.title} ({r.originalFilename}) {r.isPrimary ? '★ Default' : ''}
                    </option>
                  ))}
                </select>
              ) : (
                <p className="text-xs text-rose-600">
                  Please upload a PDF resume on your Profile page before applying.
                </p>
              )}
            </div>
            <div className="mt-6 flex justify-end gap-2">
              <button onClick={() => setApplyOpp(null)} className="px-4 py-2 text-sm rounded-xl bg-slate-100">
                Cancel
              </button>
              <button
                disabled={applying || !studentProfile?.resumes.length}
                onClick={handleApply}
                className="px-4 py-2 text-sm font-semibold rounded-xl bg-indigo-600 text-white disabled:opacity-50"
              >
                {applying ? 'Sending...' : 'Send Application'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Requirements & Qualification Check Modal */}
      {selectedOpp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[88vh] overflow-y-auto p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-4 border-b border-slate-200 pb-4">
              <div>
                <h3 className="text-xl font-bold text-slate-900">{selectedOpp.title}</h3>
                <p className="text-sm text-slate-500">{selectedOpp.companyName}</p>
              </div>
              <div className="flex items-center gap-2">
                {canManage && (
                  <button
                    onClick={() => exportEligibilityCsv(selectedOpp.id)}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-semibold hover:bg-slate-50"
                  >
                    <Download className="w-3.5 h-3.5" />
                    Download CSV
                  </button>
                )}
                <button
                  onClick={() => setSelectedOpp(null)}
                  className="px-3 py-1.5 rounded-lg bg-slate-100 text-xs font-semibold"
                >
                  Close
                </button>
              </div>
            </div>

            {selectedOpp.eligibilityRule && (
              <div className="mt-4 bg-slate-50 rounded-xl p-4 text-xs grid grid-cols-2 sm:grid-cols-4 gap-3">
                <div><strong>Min CGPA:</strong> {selectedOpp.eligibilityRule.minCgpa ?? 'Any'}</div>
                <div><strong>Max Current Backlogs:</strong> {selectedOpp.eligibilityRule.maxActiveBacklogs ?? 'Any'}</div>
                <div><strong>10th / 12th Marks:</strong> {selectedOpp.eligibilityRule.minTenthPercentage ?? '-'}% / {selectedOpp.eligibilityRule.minTwelfthOrDiplomaPercentage ?? '-'}%</div>
                <div><strong>Branches:</strong> {selectedOpp.eligibilityRule.allowedBranches.join(', ') || 'All'}</div>
                <div><strong>Passout Years:</strong> {selectedOpp.eligibilityRule.allowedGraduationYears.join(', ') || 'All'}</div>
                <div className="col-span-2"><strong>Skills Needed:</strong> {selectedOpp.eligibilityRule.requiredSkills.join(', ') || 'None'}</div>
                <div><strong>Special Approval:</strong> {selectedOpp.eligibilityRule.allowOfficerOverride ? 'Allowed' : 'Not Allowed'}</div>
              </div>
            )}

            {canManage && (
              <div className="mt-5">
                <h4 className="text-sm font-bold text-slate-900 mb-3">Student Qualification List ({evaluations.length})</h4>
                <div className="overflow-x-auto border border-slate-200 rounded-xl">
                  <table className="w-full text-xs text-left">
                    <thead className="bg-slate-50 text-slate-600">
                      <tr>
                        <th className="py-2.5 px-3">Student</th>
                        <th className="py-2.5 px-3">Branch / Year</th>
                        <th className="py-2.5 px-3">CGPA</th>
                        <th className="py-2.5 px-3">Result</th>
                        <th className="py-2.5 px-3">Details</th>
                        {isOfficerOrAdmin && <th className="py-2.5 px-3">Action</th>}
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {evaluations.map((ev) => (
                        <tr key={ev.id}>
                          <td className="py-2.5 px-3 font-medium text-slate-900">
                            {ev.studentName} <div className="text-[11px] text-slate-500">{ev.rollNumber}</div>
                          </td>
                          <td className="py-2.5 px-3">{ev.branchCode} ({ev.graduationYear})</td>
                          <td className="py-2.5 px-3">{ev.cgpa ?? '—'}</td>
                          <td className="py-2.5 px-3">
                            <StatusBadge status={ev.status} />
                            {ev.isOverridden && <div className="text-[10px] text-indigo-600 mt-0.5">Approved: {ev.overrideReason}</div>}
                          </td>
                          <td className="py-2.5 px-3 max-w-xs">
                            {ev.failedCriteria.length > 0 && <div className="text-rose-700">{ev.failedCriteria.join('; ')}</div>}
                            {ev.missingFields.length > 0 && <div className="text-amber-700">Missing: {formatMissing(ev.missingFields)}</div>}
                            {ev.failedCriteria.length === 0 && ev.missingFields.length === 0 && (
                              <span className="text-emerald-700">Meets all requirements</span>
                            )}
                          </td>
                          {isOfficerOrAdmin && (
                            <td className="py-2.5 px-3">
                              {ev.status !== 'ELIGIBLE' && selectedOpp.eligibilityRule?.allowOfficerOverride && (
                                <button
                                  onClick={() => setOverrideTarget(ev)}
                                  className="inline-flex items-center gap-1 px-2.5 py-1 rounded bg-indigo-50 text-indigo-700 font-semibold hover:bg-indigo-100"
                                >
                                  <ShieldAlert className="w-3 h-3" />
                                  Allow Anyway
                                </button>
                              )}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Special Approval Modal */}
      {overrideTarget && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-900/60 p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Give Special Approval</h3>
            <p className="text-xs text-slate-600 mt-1">
              Allow <strong>{overrideTarget.studentName}</strong> ({overrideTarget.rollNumber}) to apply for this job.
            </p>
            <textarea
              required
              rows={3}
              value={overrideReason}
              onChange={(e) => setOverrideReason(e.target.value)}
              placeholder="Write why you are giving special approval..."
              className="mt-4 w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
            />
            <div className="mt-4 flex justify-end gap-2">
              <button onClick={() => setOverrideTarget(null)} className="px-4 py-2 text-sm rounded-xl bg-slate-100">
                Cancel
              </button>
              <button onClick={handleOverride} className="px-4 py-2 text-sm font-semibold rounded-xl bg-indigo-600 text-white">
                Give Approval
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Add / Edit Job Modal */}
      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleSaveOpportunity} className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto p-6 shadow-2xl space-y-4">
            <div className="flex items-center justify-between border-b border-slate-200 pb-3">
              <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                <Briefcase className="w-5 h-5 text-indigo-600" />
                {editingId ? 'Edit Job Details' : 'Add New Job / Internship'}
              </h3>
              <button type="button" onClick={() => setShowForm(false)} className="text-sm text-slate-500">Close</button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
              {user?.role !== 'RECRUITER' && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Company</label>
                  <select value={companyId} onChange={(e) => setCompanyId(Number(e.target.value))} className="w-full px-3 py-2 rounded-xl border border-slate-300">
                    {companies.map((c) => (
                      <option key={c.id} value={c.id}>{c.name}</option>
                    ))}
                  </select>
                </div>
              )}
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Job Title</label>
                <input required value={title} onChange={(e) => setTitle(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Job Type</label>
                <select value={opportunityType} onChange={(e) => setOpportunityType(e.target.value as OpportunityType)} className="w-full px-3 py-2 rounded-xl border border-slate-300">
                  <option value="FULL_TIME">Full-Time Job</option>
                  <option value="INTERNSHIP">Internship</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Work Location Type</label>
                <select value={workMode} onChange={(e) => setWorkMode(e.target.value as WorkMode)} className="w-full px-3 py-2 rounded-xl border border-slate-300">
                  <option value="HYBRID">Hybrid (Office + Home)</option>
                  <option value="ONSITE">In Office</option>
                  <option value="REMOTE">Work from Home</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Salary / Stipend</label>
                <div className="flex gap-2">
                  <input type="number" step="0.01" value={compensationAmount} onChange={(e) => setCompensationAmount(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                  <select value={compensationUnit} onChange={(e) => setCompensationUnit(e.target.value as CompensationUnit)} className="px-2 py-2 rounded-xl border border-slate-300">
                    <option value="LPA">Lakhs/yr</option>
                    <option value="PER_MONTH">/month</option>
                    <option value="PER_ANNUM">/year</option>
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">City &amp; Open Positions</label>
                <div className="flex gap-2">
                  <input value={location} onChange={(e) => setLocation(e.target.value)} placeholder="City" className="w-full px-3 py-2 rounded-xl border border-slate-300" />
                  <input type="number" min={1} value={vacancies} onChange={(e) => setVacancies(Number(e.target.value))} className="w-20 px-3 py-2 rounded-xl border border-slate-300" />
                </div>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Start Date</label>
                <input type="datetime-local" value={openAt} onChange={(e) => setOpenAt(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Last Date to Apply</label>
                <input type="datetime-local" value={closeAt} onChange={(e) => setCloseAt(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Job Description</label>
              <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            </div>

            <div className="border-t border-slate-200 pt-3">
              <h4 className="text-sm font-bold text-slate-900 mb-2">Student Requirements</h4>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 text-xs">
                <div>
                  <label className="block font-semibold mb-1">Min CGPA</label>
                  <input type="number" step="0.01" value={minCgpa} onChange={(e) => setMinCgpa(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Max Current Backlogs</label>
                  <input type="number" value={maxActiveBacklogs} onChange={(e) => setMaxActiveBacklogs(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Max Past Backlogs</label>
                  <input type="number" value={maxTotalBacklogs} onChange={(e) => setMaxTotalBacklogs(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Min 10th Marks %</label>
                  <input type="number" step="0.1" value={minTenth} onChange={(e) => setMinTenth(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Min 12th Marks %</label>
                  <input type="number" step="0.1" value={minTwelfth} onChange={(e) => setMinTwelfth(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Allowed Branches</label>
                  <input value={allowedBranchesStr} onChange={(e) => setAllowedBranchesStr(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div>
                  <label className="block font-semibold mb-1">Passout Years</label>
                  <input value={allowedYearsStr} onChange={(e) => setAllowedYearsStr(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
                <div className="col-span-2">
                  <label className="block font-semibold mb-1">Required Skills (comma separated)</label>
                  <input value={requiredSkillsStr} onChange={(e) => setRequiredSkillsStr(e.target.value)} className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300" />
                </div>
              </div>
              <div className="mt-3 flex flex-wrap gap-4 text-xs">
                <label className="flex items-center gap-1.5">
                  <input type="checkbox" checked={requireResume} onChange={(e) => setRequireResume(e.target.checked)} />
                  Must upload a PDF resume
                </label>
                <label className="flex items-center gap-1.5">
                  <input type="checkbox" checked={allowOverride} onChange={(e) => setAllowOverride(e.target.checked)} />
                  Admin can give special approval
                </label>
                {!editingId && (
                  <label className="flex items-center gap-1.5">
                    <input type="checkbox" checked={submitForApproval} onChange={(e) => setSubmitForApproval(e.target.checked)} />
                    Open for students right away
                  </label>
                )}
              </div>
            </div>

            <div className="flex justify-end gap-2 pt-3 border-t border-slate-200">
              <button type="button" onClick={() => setShowForm(false)} className="px-4 py-2 text-sm rounded-xl bg-slate-100">Cancel</button>
              <button type="submit" className="px-5 py-2 text-sm font-semibold rounded-xl bg-indigo-600 text-white">Save Job</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
