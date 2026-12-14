import React, { useEffect, useState } from 'react';
import { Download, Printer, AlertTriangle } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { DashboardSummary, DataQualityIssue } from '../types';
import { LoadingCards } from '../components/Skeleton';

export const ReportsPage: React.FC = () => {
  const { showToast } = useToast();
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [issues, setIssues] = useState<DataQualityIssue[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      apiClient.get<DashboardSummary>('/analytics/dashboard'),
      apiClient.get<DataQualityIssue[]>('/analytics/data-quality'),
    ])
      .then(([sRes, qRes]) => {
        setSummary(sRes.data);
        setIssues(qRes.data);
      })
      .catch((err) => showToast(getApiErrorMessage(err), 'error'))
      .finally(() => setLoading(false));
  }, [showToast]);

  const downloadCsv = async (path: string, filename: string) => {
    try {
      const res = await apiClient.get(path, { responseType: 'blob' });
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

  if (loading || !summary) return <LoadingCards count={3} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Reports &amp; Missing Info</h1>
          <p className="text-sm text-slate-500">Download spreadsheets, print summaries, and spot students with incomplete profiles.</p>
        </div>
        <div className="flex flex-wrap gap-2 no-print">
          <button
            onClick={() => downloadCsv('/exports/placements.csv', 'placement_outcomes.csv')}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-indigo-600 text-white text-xs font-semibold"
          >
            <Download className="w-4 h-4" /> Download Placements (CSV)
          </button>
          <button
            onClick={() => downloadCsv('/exports/applications.csv', 'applications_report.csv')}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 bg-white text-xs font-semibold"
          >
            <Download className="w-4 h-4" /> Download Applications (CSV)
          </button>
          <button
            onClick={() => window.print()}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-slate-900 text-white text-xs font-semibold"
          >
            <Printer className="w-4 h-4" /> Print / Save PDF
          </button>
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Placement Summary</h2>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-sm">
          <div className="p-3 rounded-xl bg-slate-50">
            <div className="text-xs text-slate-500">Total Students</div>
            <div className="text-xl font-bold">{summary.totalStudents}</div>
          </div>
          <div className="p-3 rounded-xl bg-slate-50">
            <div className="text-xs text-slate-500">Students Placed</div>
            <div className="text-xl font-bold text-emerald-700">{summary.placedStudents} ({summary.overallPlacementPercent}%)</div>
          </div>
          <div className="p-3 rounded-xl bg-slate-50">
            <div className="text-xs text-slate-500">Average Salary (LPA)</div>
            <div className="text-xl font-bold">{summary.averageCtcLpa}</div>
          </div>
          <div className="p-3 rounded-xl bg-slate-50">
            <div className="text-xs text-slate-500">Highest Salary (LPA)</div>
            <div className="text-xl font-bold">{summary.highestCtcLpa}</div>
          </div>
        </div>

        <h3 className="text-sm font-bold text-slate-800 pt-2">Placements by Branch</h3>
        <p className="text-xs text-slate-500">Estimated from past student placement records</p>
        <table className="w-full text-xs text-left border-t border-slate-200">
          <thead className="text-slate-500 border-b border-slate-200">
            <tr>
              <th className="py-2">Branch</th>
              <th className="py-2">Total Students</th>
              <th className="py-2">Placed</th>
              <th className="py-2">Rate</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {summary.branchStats.map((b) => (
              <tr key={b.branchCode}>
                <td className="py-2 font-semibold">{b.branchCode} - {b.branchName}</td>
                <td className="py-2">{b.totalStudents}</td>
                <td className="py-2">{b.placedStudents}</td>
                <td className="py-2 font-bold">{b.placementRatePercent}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
        <div className="flex items-center gap-2 mb-3">
          <AlertTriangle className="w-5 h-5 text-amber-600" />
          <h2 className="text-lg font-bold text-slate-900">Students Missing Info ({issues.length})</h2>
        </div>
        <div className="space-y-2.5 text-xs">
          {issues.length === 0 ? (
            <p className="text-emerald-700 font-medium">All student profiles are complete and approved.</p>
          ) : (
            issues.map((item) => (
              <div key={item.studentId} className="p-3 rounded-xl bg-amber-50/70 border border-amber-200 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                <div>
                  <span className="font-bold text-slate-900">{item.studentName}</span> ({item.rollNumber} • {item.branchCode})
                </div>
                <div className="text-amber-900 font-medium">{item.issues.join(' • ')}</div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
