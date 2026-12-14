import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import {
  Users,
  Building2,
  Briefcase,
  CheckCircle2,
  CalendarClock,
  TrendingUp,
} from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { DashboardSummary, StudentProfileResponse } from '../types';
import { LoadingCards } from '../components/Skeleton';

const PIE_COLORS = ['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#ef4444', '#64748b'];

const STATUS_NAMES: Record<string, string> = {
  APPLIED: 'Applied',
  UNDER_REVIEW: 'Reviewing',
  SHORTLISTED: 'Shortlisted',
  ASSESSMENT: 'Test',
  INTERVIEW: 'Interview',
  SELECTED: 'Offered',
  OFFER_ACCEPTED: 'Accepted',
  REJECTED: 'Not Selected',
  WITHDRAWN: 'Withdrawn',
};

export const DashboardPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [studentProfile, setStudentProfile] = useState<StudentProfileResponse | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      try {
        const res = await apiClient.get<DashboardSummary>('/analytics/dashboard');
        setSummary(res.data);
        if (user?.role === 'STUDENT') {
          const prof = await apiClient.get<StudentProfileResponse>('/students/me');
          setStudentProfile(prof.data);
        }
      } catch (err) {
        showToast(getApiErrorMessage(err), 'error');
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, [user?.role, showToast]);

  if (loading) {
    return (
      <div className="space-y-6">
        <LoadingCards count={4} />
        <LoadingCards count={2} />
      </div>
    );
  }

  if (!summary) return null;

  const isStudent = user?.role === 'STUDENT';

  const statsCards = isStudent
    ? [
        {
          label: 'Profile Done',
          value: `${studentProfile?.profileCompletionPercent ?? 0}%`,
          sub: studentProfile?.academics?.isVerified ? 'Marks verified by college' : 'Waiting for marks check',
          icon: <Users className="w-5 h-5 text-indigo-600" />,
        },
        {
          label: 'Jobs You Qualify For',
          value: summary.eligibleOpportunitiesCount,
          sub: summary.needsInfoOpportunitiesCount > 0 ? `${summary.needsInfoOpportunitiesCount} need more profile info` : 'Ready to apply',
          icon: <CheckCircle2 className="w-5 h-5 text-emerald-600" />,
        },
        {
          label: 'Your Applications',
          value: summary.totalApplications,
          sub: `${summary.shortlistedCount} moved to next round`,
          icon: <Briefcase className="w-5 h-5 text-sky-600" />,
        },
        {
          label: 'Upcoming Interviews',
          value: summary.upcomingInterviews,
          sub: studentProfile?.placementStatus === 'PLACED' ? 'You got a job offer!' : 'Keep checking schedule',
          icon: <CalendarClock className="w-5 h-5 text-amber-600" />,
        },
      ]
    : [
        {
          label: 'Total Students',
          value: summary.totalStudents,
          sub: `${summary.placedStudents} got jobs (${summary.overallPlacementPercent}%)`,
          icon: <Users className="w-5 h-5 text-indigo-600" />,
        },
        {
          label: 'Approved Companies',
          value: `${summary.verifiedCompanies} of ${summary.totalCompanies}`,
          sub: `${summary.openPlacementDrives} jobs & ${summary.openInternships} internships open`,
          icon: <Building2 className="w-5 h-5 text-sky-600" />,
        },
        {
          label: 'Total Applications',
          value: summary.totalApplications,
          sub: `${summary.shortlistedCount} shortlisted, ${summary.selectedCount} selected`,
          icon: <Briefcase className="w-5 h-5 text-emerald-600" />,
        },
        {
          label: 'Average / Top Salary',
          value: `${summary.averageCtcLpa} / ${summary.highestCtcLpa} LPA`,
          sub: `${summary.upcomingInterviews} upcoming interviews`,
          icon: <TrendingUp className="w-5 h-5 text-amber-600" />,
        },
      ];

  const funnelData = summary.applicationFunnel.map((f) => ({
    ...f,
    label: STATUS_NAMES[f.status] || f.status,
  }));

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Welcome, {user?.fullName}
          </h1>
          <p className="text-sm text-slate-500 mt-0.5">
            {isStudent
              ? 'Check which jobs fit your marks and skills, track your applications, and view interview times.'
              : 'Manage jobs, check who qualifies, schedule interviews, and track student placements.'}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link
            to="/opportunities"
            className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-semibold"
          >
            {isStudent ? 'Find Jobs' : 'Manage Jobs'}
          </Link>
          <Link
            to={isStudent ? '/profile' : '/interviews'}
            className="px-4 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-800 text-sm font-semibold"
          >
            {isStudent ? 'Update My Resume' : 'Schedule Interviews'}
          </Link>
        </div>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {statsCards.map((c) => (
          <div key={c.label} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-500">{c.label}</span>
              <div className="p-2 rounded-xl bg-slate-50">{c.icon}</div>
            </div>
            <div className="mt-2.5 text-2xl font-bold text-slate-900">{c.value}</div>
            <div className="mt-1 text-xs text-slate-500">{c.sub}</div>
          </div>
        ))}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Job Placements by Branch (%)</h2>
          <p className="text-xs text-slate-500 mt-0.5 mb-4">Estimated from past student placement records</p>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={summary.branchStats}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="branchCode" tick={{ fontSize: 12 }} />
                <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="placementRatePercent" name="Placed (%)" fill="#4f46e5" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Application Progress</h2>
          <p className="text-xs text-slate-500 mt-0.5 mb-4">Where applications currently stand</p>
          <div className="h-64">
            {funnelData.length === 0 ? (
              <div className="h-full flex items-center justify-center text-sm text-slate-400">
                No applications submitted yet
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={funnelData}
                    dataKey="count"
                    nameKey="label"
                    cx="50%"
                    cy="50%"
                    outerRadius={85}
                    label={({ label, count }) => `${label}: ${count}`}
                  >
                    {funnelData.map((_, idx) => (
                      <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>

      {/* Company Table */}
      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
        <h2 className="text-base font-bold text-slate-900 mb-4">Hiring by Company</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="text-xs text-slate-500 border-b border-slate-200">
              <tr>
                <th className="py-2.5 pr-4">Company</th>
                <th className="py-2.5 pr-4">Open Roles</th>
                <th className="py-2.5 pr-4">Applicants</th>
                <th className="py-2.5 pr-4">In Interview / Shortlisted</th>
                <th className="py-2.5">Hired</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {summary.companyStats.map((cs) => (
                <tr key={cs.companyName}>
                  <td className="py-3 pr-4 font-semibold text-slate-900">{cs.companyName}</td>
                  <td className="py-3 pr-4">{cs.opportunitiesCount}</td>
                  <td className="py-3 pr-4">{cs.applicationsCount}</td>
                  <td className="py-3 pr-4">{cs.shortlistedCount}</td>
                  <td className="py-3 font-semibold text-emerald-700">{cs.selectedCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
