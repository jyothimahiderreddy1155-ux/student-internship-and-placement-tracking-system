import React, { useCallback, useEffect, useState } from 'react';
import { Download, Clock, FileCheck2 } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { ApplicationResponse, ApplicationStatus } from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { EmptyState } from '../components/EmptyState';
import { LoadingCards } from '../components/Skeleton';
import { ConfirmModal } from '../components/ConfirmModal';

const STATUS_OPTIONS: { value: ApplicationStatus; label: string }[] = [
  { value: 'APPLIED', label: 'Applied' },
  { value: 'UNDER_REVIEW', label: 'Being Reviewed' },
  { value: 'SHORTLISTED', label: 'Shortlisted' },
  { value: 'ASSESSMENT', label: 'Test Round' },
  { value: 'INTERVIEW', label: 'Interview Stage' },
  { value: 'SELECTED', label: 'Job Offered' },
  { value: 'OFFER_ACCEPTED', label: 'Offer Accepted' },
  { value: 'REJECTED', label: 'Not Selected' },
  { value: 'WITHDRAWN', label: 'Withdrawn' },
];

const ACTION_LABELS: Partial<Record<ApplicationStatus, string>> = {
  UNDER_REVIEW: 'Review',
  SHORTLISTED: 'Shortlist',
  ASSESSMENT: 'Move to Test',
  INTERVIEW: 'Move to Interview',
  SELECTED: 'Select / Offer Job',
  REJECTED: 'Reject',
};

export const ApplicationsPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [applications, setApplications] = useState<ApplicationResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [timelineApp, setTimelineApp] = useState<ApplicationResponse | null>(null);
  const [withdrawTarget, setWithdrawTarget] = useState<ApplicationResponse | null>(null);
  const [actionModal, setActionModal] = useState<{ app: ApplicationResponse; target: ApplicationStatus } | null>(null);
  const [remarks, setRemarks] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const url = user?.role === 'STUDENT' ? '/applications/me' : '/applications';
      const res = await apiClient.get<ApplicationResponse[]>(url);
      setApplications(res.data);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast, user?.role]);

  useEffect(() => {
    void load();
  }, [load]);

  const downloadResume = async (resumeId: number, filename: string) => {
    try {
      const res = await apiClient.get(`/resumes/${resumeId}/download`, { responseType: 'blob' });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const performTransition = async (appId: number, targetStatus: ApplicationStatus, note?: string) => {
    try {
      await apiClient.patch(`/applications/${appId}/status`, { targetStatus, remarks: note });
      showToast('Application updated!', 'success');
      setWithdrawTarget(null);
      setActionModal(null);
      setRemarks('');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const canManage = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN' || user?.role === 'RECRUITER';

  const nextTransitions = (status: ApplicationStatus): ApplicationStatus[] => {
    switch (status) {
      case 'APPLIED':
        return ['UNDER_REVIEW', 'SHORTLISTED', 'REJECTED'];
      case 'UNDER_REVIEW':
        return ['SHORTLISTED', 'ASSESSMENT', 'REJECTED'];
      case 'SHORTLISTED':
        return ['ASSESSMENT', 'INTERVIEW', 'SELECTED', 'REJECTED'];
      case 'ASSESSMENT':
        return ['INTERVIEW', 'SELECTED', 'REJECTED'];
      case 'INTERVIEW':
        return ['SELECTED', 'REJECTED'];
      default:
        return [];
    }
  };

  const filtered = applications.filter((a) => statusFilter === 'ALL' || a.status === statusFilter);

  if (loading) return <LoadingCards count={3} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            {user?.role === 'STUDENT' ? 'My Job Applications' : 'Student Applications'}
          </h1>
          <p className="text-sm text-slate-500">Track every application step by step from applied to job offer.</p>
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="px-3.5 py-2 rounded-xl border border-slate-300 bg-white text-sm"
        >
          <option value="ALL">All Stages</option>
          {STATUS_OPTIONS.map((s) => (
            <option key={s.value} value={s.value}>{s.label}</option>
          ))}
        </select>
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          title="No applications yet"
          description={user?.role === 'STUDENT' ? 'Go to Jobs & Internships to apply for roles you qualify for.' : 'No applications in this stage.'}
        />
      ) : (
        <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Job &amp; Company</th>
                {canManage && <th className="py-3 px-4">Student</th>}
                <th className="py-3 px-4">Resume</th>
                <th className="py-3 px-4">Stage</th>
                <th className="py-3 px-4">Applied On</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filtered.map((app) => (
                <tr key={app.id} className="hover:bg-slate-50/70">
                  <td className="py-3.5 px-4">
                    <div className="font-semibold text-slate-900">{app.opportunityTitle}</div>
                    <div className="text-xs text-slate-500">{app.companyName}</div>
                  </td>
                  {canManage && (
                    <td className="py-3.5 px-4">
                      <div className="font-medium text-slate-900">{app.studentName}</div>
                      <div className="text-xs text-slate-500">
                        {app.rollNumber} • {app.branchCode} • CGPA {app.cgpa ?? '—'}
                      </div>
                    </td>
                  )}
                  <td className="py-3.5 px-4">
                    <button
                      onClick={() => downloadResume(app.resumeId, app.resumeFilename)}
                      className="inline-flex items-center gap-1.5 text-xs font-semibold text-indigo-600 hover:text-indigo-700"
                    >
                      <Download className="w-3.5 h-3.5" />
                      {app.resumeTitle}
                    </button>
                  </td>
                  <td className="py-3.5 px-4">
                    <StatusBadge status={app.status} />
                  </td>
                  <td className="py-3.5 px-4 text-xs text-slate-500">
                    {new Date(app.appliedAt).toLocaleDateString()}
                  </td>
                  <td className="py-3.5 px-4 text-right">
                    <div className="inline-flex flex-wrap justify-end gap-1.5">
                      <button
                        onClick={() => setTimelineApp(app)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-200 text-xs font-medium hover:bg-slate-100"
                      >
                        <Clock className="w-3.5 h-3.5" />
                        Updates
                      </button>

                      {user?.role === 'STUDENT' && ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'ASSESSMENT', 'INTERVIEW'].includes(app.status) && (
                        <button
                          onClick={() => setWithdrawTarget(app)}
                          className="px-2.5 py-1 rounded-lg bg-rose-50 text-rose-700 text-xs font-semibold hover:bg-rose-100"
                        >
                          Cancel App
                        </button>
                      )}

                      {user?.role === 'STUDENT' && app.status === 'SELECTED' && (
                        <>
                          <button
                            onClick={() => performTransition(app.id, 'OFFER_ACCEPTED', 'Student accepted offer')}
                            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-emerald-600 text-white text-xs font-semibold"
                          >
                            <FileCheck2 className="w-3.5 h-3.5" />
                            Accept Offer
                          </button>
                          <button
                            onClick={() => performTransition(app.id, 'OFFER_DECLINED', 'Student declined offer')}
                            className="px-2.5 py-1 rounded-lg bg-slate-200 text-slate-700 text-xs font-semibold"
                          >
                            Decline
                          </button>
                        </>
                      )}

                      {canManage &&
                        nextTransitions(app.status).map((target) => (
                          <button
                            key={target}
                            onClick={() => setActionModal({ app, target })}
                            className={`px-2.5 py-1 rounded-lg text-xs font-semibold ${
                              target === 'REJECTED'
                                ? 'bg-rose-50 text-rose-700 hover:bg-rose-100'
                                : target === 'SELECTED'
                                  ? 'bg-emerald-600 text-white hover:bg-emerald-700'
                                  : 'bg-indigo-50 text-indigo-700 hover:bg-indigo-100'
                            }`}
                          >
                            {ACTION_LABELS[target] || target}
                          </button>
                        ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Timeline Modal */}
      {timelineApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 shadow-xl">
            <div className="flex justify-between items-start">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Application Updates</h3>
                <p className="text-xs text-slate-500">
                  {timelineApp.opportunityTitle} • {timelineApp.studentName}
                </p>
              </div>
              <button onClick={() => setTimelineApp(null)} className="text-xs font-semibold text-slate-500">Close</button>
            </div>
            <div className="mt-5 space-y-4">
              {timelineApp.history.map((h) => (
                <div key={h.id} className="flex gap-3 border-l-2 border-indigo-200 pl-4 pb-1">
                  <div className="flex-1">
                    <div className="flex items-center gap-2">
                      <StatusBadge status={h.toStatus} />
                    </div>
                    <p className="text-xs text-slate-600 mt-1">{h.remarks || 'Stage updated'}</p>
                    <p className="text-[11px] text-slate-400 mt-0.5">
                      Updated by {h.changedByName} • {new Date(h.changedAt).toLocaleString()}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Withdraw Confirmation */}
      <ConfirmModal
        open={!!withdrawTarget}
        title="Cancel Your Application?"
        description={`Are you sure you want to withdraw from ${withdrawTarget?.opportunityTitle}? You won't be able to apply again for this job.`}
        confirmLabel="Yes, Cancel Application"
        variant="danger"
        onCancel={() => setWithdrawTarget(null)}
        onConfirm={() => withdrawTarget && performTransition(withdrawTarget.id, 'WITHDRAWN', 'Withdrawn by student')}
      />

      {/* Admin Transition Modal */}
      {actionModal && (
        <ConfirmModal
          open={true}
          title={`${ACTION_LABELS[actionModal.target] || actionModal.target} — ${actionModal.app.studentName}`}
          description={`Updating application for ${actionModal.app.opportunityTitle}.`}
          confirmLabel="Confirm"
          variant={actionModal.target === 'REJECTED' ? 'danger' : 'primary'}
          onCancel={() => setActionModal(null)}
          onConfirm={() => performTransition(actionModal.app.id, actionModal.target, remarks)}
        >
          <textarea
            rows={2}
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
            placeholder="Add an optional note for the student..."
            className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
          />
        </ConfirmModal>
      )}
    </div>
  );
};
