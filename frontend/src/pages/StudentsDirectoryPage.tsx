import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, ShieldAlert } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { StudentProfileResponse } from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { LoadingCards } from '../components/Skeleton';

export const StudentsDirectoryPage: React.FC = () => {
  const { showToast } = useToast();
  const [students, setStudents] = useState<StudentProfileResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<StudentProfileResponse[]>('/students');
      setStudents(res.data);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    void load();
  }, [load]);

  const toggleVerify = async (studentId: number, verified: boolean) => {
    try {
      await apiClient.patch(`/students/${studentId}/academics/verify`, { verified });
      showToast(verified ? 'Student marks approved' : 'Approval removed', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingCards count={3} />;

  const filtered = students.filter((s) =>
    `${s.fullName} ${s.rollNumber} ${s.branchCode}`.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Students</h1>
          <p className="text-sm text-slate-500">Check student profiles, approve their marks, and see placement status.</p>
        </div>
        <input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search name, roll number, branch..."
          className="px-3.5 py-2 rounded-xl border border-slate-300 text-sm bg-white w-full sm:w-64"
        />
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
            <tr>
              <th className="py-3 px-4">Student</th>
              <th className="py-3 px-4">Branch / Year</th>
              <th className="py-3 px-4">Marks</th>
              <th className="py-3 px-4">Profile</th>
              <th className="py-3 px-4">Job Status</th>
              <th className="py-3 px-4 text-right">Marks Approval</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {filtered.map((s) => (
              <tr key={s.id}>
                <td className="py-3 px-4">
                  <div className="font-semibold text-slate-900">{s.fullName}</div>
                  <div className="text-xs text-slate-500">{s.rollNumber} • {s.email}</div>
                </td>
                <td className="py-3 px-4 text-xs">{s.branchCode} • {s.graduationYear}</td>
                <td className="py-3 px-4 text-xs">
                  CGPA: <strong>{s.academics?.cgpa ?? '—'}</strong> • Backlogs: {s.academics?.activeBacklogs ?? '—'}
                </td>
                <td className="py-3 px-4 text-xs">{s.profileCompletionPercent}% done ({s.resumes.length} resume)</td>
                <td className="py-3 px-4">
                  <StatusBadge status={s.placementStatus} />
                </td>
                <td className="py-3 px-4 text-right">
                  {s.academics?.isVerified ? (
                    <button
                      onClick={() => toggleVerify(s.id, false)}
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-emerald-50 text-emerald-700 text-xs font-semibold"
                    >
                      <CheckCircle2 className="w-3.5 h-3.5" /> Marks Approved
                    </button>
                  ) : (
                    <button
                      onClick={() => toggleVerify(s.id, true)}
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-amber-50 text-amber-800 text-xs font-semibold hover:bg-amber-100"
                    >
                      <ShieldAlert className="w-3.5 h-3.5" /> Approve Marks
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
