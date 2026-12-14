import React, { useCallback, useEffect, useState } from 'react';
import { Building2, Plus, CheckCircle2, Ban } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Company, CompanyVerificationStatus } from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { LoadingCards } from '../components/Skeleton';

export const CompaniesPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [companies, setCompanies] = useState<Company[]>([]);
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [name, setName] = useState('');
  const [industry, setIndustry] = useState('');
  const [website, setWebsite] = useState('');
  const [headquarters, setHeadquarters] = useState('');
  const [description, setDescription] = useState('');

  const isOfficerOrAdmin = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN';

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<Company[]>('/companies');
      setCompanies(res.data);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/companies', { name, industry, website, headquarters, description });
      showToast('Company added!', 'success');
      setShowAdd(false);
      setName('');
      setIndustry('');
      setWebsite('');
      setHeadquarters('');
      setDescription('');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const verify = async (id: number, status: CompanyVerificationStatus) => {
    try {
      await apiClient.patch(`/companies/${id}/verify`, { status });
      showToast(status === 'VERIFIED' ? 'Company approved' : 'Company paused', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingCards count={3} />;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Hiring Companies</h1>
          <p className="text-sm text-slate-500">Add and approve companies before opening jobs for students.</p>
        </div>
        {isOfficerOrAdmin && (
          <button
            onClick={() => setShowAdd(true)}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold"
          >
            <Plus className="w-4 h-4" /> Add Company
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
        {companies.map((c) => (
          <div key={c.id} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
            <div>
              <div className="flex items-start justify-between gap-2">
                <div className="p-2 rounded-xl bg-indigo-50 text-indigo-600">
                  <Building2 className="w-5 h-5" />
                </div>
                <StatusBadge status={c.verificationStatus} />
              </div>
              <h3 className="text-lg font-bold text-slate-900 mt-3">{c.name}</h3>
              <p className="text-xs text-slate-500">{c.industry || 'Industry'} • {c.headquarters || 'Location'}</p>
              {c.description && <p className="text-xs text-slate-600 mt-2 line-clamp-3">{c.description}</p>}
              {c.website && (
                <a href={c.website} target="_blank" rel="noreferrer" className="inline-block mt-2 text-xs text-indigo-600 underline">
                  {c.website}
                </a>
              )}
            </div>

            {isOfficerOrAdmin && (
              <div className="mt-4 pt-3 border-t border-slate-100 flex gap-2">
                {c.verificationStatus !== 'VERIFIED' && (
                  <button
                    onClick={() => verify(c.id, 'VERIFIED')}
                    className="flex-1 inline-flex items-center justify-center gap-1 py-1.5 rounded-lg bg-emerald-600 text-white text-xs font-semibold"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5" /> Approve
                  </button>
                )}
                {c.verificationStatus !== 'SUSPENDED' && (
                  <button
                    onClick={() => verify(c.id, 'SUSPENDED')}
                    className="flex-1 inline-flex items-center justify-center gap-1 py-1.5 rounded-lg bg-rose-50 text-rose-700 text-xs font-semibold"
                  >
                    <Ban className="w-3.5 h-3.5" /> Pause
                  </button>
                )}
              </div>
            )}
          </div>
        ))}
      </div>

      {showAdd && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleCreate} className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-3">
            <h3 className="text-lg font-bold text-slate-900">Add Company</h3>
            <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Company Name" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <input value={industry} onChange={(e) => setIndustry(e.target.value)} placeholder="Type of Work (e.g., Software)" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <input value={headquarters} onChange={(e) => setHeadquarters(e.target.value)} placeholder="Main City" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <input value={website} onChange={(e) => setWebsite(e.target.value)} placeholder="Website (https://...)" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="About the company" className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowAdd(false)} className="px-4 py-2 rounded-xl bg-slate-100 text-sm">Cancel</button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold">Save</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
