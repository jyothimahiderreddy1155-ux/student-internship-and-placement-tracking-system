import React from 'react';

const STYLES: Record<string, string> = {
  ELIGIBLE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  INELIGIBLE: 'bg-rose-50 text-rose-700 border-rose-200',
  NEEDS_INFO: 'bg-amber-50 text-amber-700 border-amber-200',
  VERIFIED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PENDING_VERIFICATION: 'bg-amber-50 text-amber-700 border-amber-200',
  SUSPENDED: 'bg-rose-50 text-rose-700 border-rose-200',
  APPLICATIONS_OPEN: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PUBLISHED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  PENDING_APPROVAL: 'bg-amber-50 text-amber-700 border-amber-200',
  DRAFT: 'bg-slate-100 text-slate-700 border-slate-200',
  APPLICATIONS_CLOSED: 'bg-slate-100 text-slate-700 border-slate-200',
  IN_PROGRESS: 'bg-blue-50 text-blue-700 border-blue-200',
  COMPLETED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  CANCELLED: 'bg-rose-50 text-rose-700 border-rose-200',
  APPLIED: 'bg-slate-100 text-slate-700 border-slate-200',
  UNDER_REVIEW: 'bg-sky-50 text-sky-700 border-sky-200',
  SHORTLISTED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  ASSESSMENT: 'bg-purple-50 text-purple-700 border-purple-200',
  INTERVIEW: 'bg-amber-50 text-amber-700 border-amber-200',
  SELECTED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  OFFER_ACCEPTED: 'bg-emerald-100 text-emerald-800 border-emerald-300',
  OFFER_DECLINED: 'bg-slate-100 text-slate-600 border-slate-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',
  WITHDRAWN: 'bg-slate-100 text-slate-500 border-slate-200',
  SCHEDULED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  RESCHEDULED: 'bg-amber-50 text-amber-700 border-amber-200',
  PLACED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  IN_PROCESS: 'bg-blue-50 text-blue-700 border-blue-200',
  UNPLACED: 'bg-slate-100 text-slate-700 border-slate-200',
};

const FRIENDLY_LABELS: Record<string, string> = {
  ELIGIBLE: 'You Qualify',
  INELIGIBLE: 'Not Qualified',
  NEEDS_INFO: 'Profile Incomplete',
  VERIFIED: 'Approved',
  PENDING_VERIFICATION: 'Waiting Approval',
  SUSPENDED: 'Paused',
  APPLICATIONS_OPEN: 'Open',
  PUBLISHED: 'Open Soon',
  PENDING_APPROVAL: 'Waiting Approval',
  DRAFT: 'Draft',
  APPLICATIONS_CLOSED: 'Closed',
  IN_PROGRESS: 'Interviews Ongoing',
  COMPLETED: 'Finished',
  CANCELLED: 'Cancelled',
  FULL_TIME: 'Full-Time Job',
  INTERNSHIP: 'Internship',
  APPLIED: 'Applied',
  UNDER_REVIEW: 'Being Reviewed',
  SHORTLISTED: 'Shortlisted',
  ASSESSMENT: 'Test Round',
  INTERVIEW: 'Interview Stage',
  SELECTED: 'Job Offered',
  OFFER_ACCEPTED: 'Offer Accepted',
  OFFER_DECLINED: 'Offer Declined',
  REJECTED: 'Not Selected',
  WITHDRAWN: 'Withdrawn',
  SCHEDULED: 'Scheduled',
  RESCHEDULED: 'Time Changed',
  PLACED: 'Got a Job',
  IN_PROCESS: 'Applying',
  UNPLACED: 'Looking for Job',
  OPTED_OUT: 'Not Participating',
};

export const StatusBadge: React.FC<{ status: string; label?: string }> = ({ status, label }) => {
  const cls = STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200';
  const text = label || FRIENDLY_LABELS[status] || status.replace(/_/g, ' ');
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${cls}`}>
      {text}
    </span>
  );
};
