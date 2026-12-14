import React, { useCallback, useEffect, useState } from 'react';
import { UserPlus } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { AcademicBatch, Branch, Department, RoleName, UserSummary } from '../types';
import { LoadingCards } from '../components/Skeleton';

export const AdminUsersPage: React.FC = () => {
  const { showToast } = useToast();
  const [users, setUsers] = useState<UserSummary[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [branches, setBranches] = useState<Branch[]>([]);
  const [batches, setBatches] = useState<AcademicBatch[]>([]);
  const [loading, setLoading] = useState(true);

  const [showCreateUser, setShowCreateUser] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('Password@123');
  const [fullName, setFullName] = useState('');
  const [role, setRole] = useState<RoleName>('STUDENT');
  const [rollNumber, setRollNumber] = useState('');
  const [branchId, setBranchId] = useState<number | ''>('');
  const [batchId, setBatchId] = useState<number | ''>('');

  const [deptCode, setDeptCode] = useState('');
  const [deptName, setDeptName] = useState('');
  const [branchCode, setBranchCode] = useState('');
  const [branchName, setBranchName] = useState('');
  const [branchDeptId, setBranchDeptId] = useState<number | ''>('');
  const [batchYear, setBatchYear] = useState('2028');
  const [batchLabel, setBatchLabel] = useState('Batch 2028');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [uRes, dRes, brRes, baRes] = await Promise.all([
        apiClient.get<UserSummary[]>('/admin/users'),
        apiClient.get<Department[]>('/master/departments'),
        apiClient.get<Branch[]>('/master/branches'),
        apiClient.get<AcademicBatch[]>('/master/batches'),
      ]);
      setUsers(uRes.data);
      setDepartments(dRes.data);
      setBranches(brRes.data);
      setBatches(baRes.data);
      if (dRes.data.length && !branchDeptId) setBranchDeptId(dRes.data[0].id);
      if (brRes.data.length && !branchId) setBranchId(brRes.data[0].id);
      if (baRes.data.length && !batchId) setBatchId(baRes.data[0].id);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [batchId, branchDeptId, branchId, showToast]);

  useEffect(() => {
    void load();
  }, [load]);

  const toggleStatus = async (u: UserSummary) => {
    try {
      await apiClient.patch(`/admin/users/${u.id}/status`, { isActive: !u.isActive });
      showToast(`Account ${u.isActive ? 'paused' : 'activated'}`, 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleCreateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/admin/users', {
        email,
        password,
        fullName,
        role,
        rollNumber: role === 'STUDENT' ? rollNumber : undefined,
        branchId: role === 'STUDENT' ? Number(branchId) : undefined,
        batchId: role === 'STUDENT' ? Number(batchId) : undefined,
      });
      showToast('Account created!', 'success');
      setShowCreateUser(false);
      setEmail('');
      setFullName('');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const createDept = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/master/departments', { code: deptCode, name: deptName });
      setDeptCode('');
      setDeptName('');
      showToast('Department added', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const createBranch = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/master/branches', {
        departmentId: Number(branchDeptId),
        code: branchCode,
        name: branchName,
        degreeType: 'B.Tech',
      });
      setBranchCode('');
      setBranchName('');
      showToast('Branch added', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const createBatch = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/master/batches', { graduationYear: Number(batchYear), label: batchLabel, active: true });
      showToast('Passout batch added', 'success');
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
          <h1 className="text-2xl font-bold text-slate-900">Users &amp; College Branches</h1>
          <p className="text-sm text-slate-500">Add Admin or Student accounts and manage college departments, branches, and years.</p>
        </div>
        <button
          onClick={() => setShowCreateUser(true)}
          className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold"
        >
          <UserPlus className="w-4 h-4" /> Add Account
        </button>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
            <tr>
              <th className="py-3 px-4">Person</th>
              <th className="py-3 px-4">Account Type</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {users.map((u) => (
              <tr key={u.id}>
                <td className="py-3 px-4">
                  <div className="font-semibold text-slate-900">{u.fullName}</div>
                  <div className="text-xs text-slate-500">{u.email}</div>
                </td>
                <td className="py-3 px-4 text-xs font-semibold">{u.role === 'ADMIN' ? 'Admin' : u.role === 'STUDENT' ? 'Student' : u.role.replace(/_/g, ' ')}</td>
                <td className="py-3 px-4">
                  <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${u.isActive ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}`}>
                    {u.isActive ? 'Active' : 'Paused'}
                  </span>
                </td>
                <td className="py-3 px-4 text-right">
                  <button
                    onClick={() => toggleStatus(u)}
                    className={`px-3 py-1 rounded-lg text-xs font-semibold ${u.isActive ? 'bg-rose-50 text-rose-700' : 'bg-emerald-50 text-emerald-700'}`}
                  >
                    {u.isActive ? 'Pause' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Departments ({departments.length})</h3>
          <form onSubmit={createDept} className="flex gap-2 text-xs">
            <input required value={deptCode} onChange={(e) => setDeptCode(e.target.value)} placeholder="Code" className="w-20 px-2.5 py-1.5 rounded-lg border border-slate-300" />
            <input required value={deptName} onChange={(e) => setDeptName(e.target.value)} placeholder="Department Name" className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-300" />
            <button type="submit" className="px-3 py-1.5 rounded-lg bg-indigo-600 text-white font-semibold">Add</button>
          </form>
          <ul className="text-xs space-y-1 text-slate-600">
            {departments.map((d) => <li key={d.id}>• <strong>{d.code}</strong> — {d.name}</li>)}
          </ul>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Branches ({branches.length})</h3>
          <form onSubmit={createBranch} className="space-y-2 text-xs">
            <div className="flex gap-2">
              <select value={branchDeptId} onChange={(e) => setBranchDeptId(Number(e.target.value))} className="px-2 py-1.5 rounded-lg border border-slate-300">
                {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
              </select>
              <input required value={branchCode} onChange={(e) => setBranchCode(e.target.value)} placeholder="Code" className="w-20 px-2.5 py-1.5 rounded-lg border border-slate-300" />
              <input required value={branchName} onChange={(e) => setBranchName(e.target.value)} placeholder="Name" className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-300" />
            </div>
            <button type="submit" className="w-full py-1.5 rounded-lg bg-indigo-600 text-white font-semibold">Add Branch</button>
          </form>
          <ul className="text-xs space-y-1 text-slate-600">
            {branches.map((b) => <li key={b.id}>• <strong>{b.code}</strong> — {b.name}</li>)}
          </ul>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Passout Years ({batches.length})</h3>
          <form onSubmit={createBatch} className="flex gap-2 text-xs">
            <input required type="number" value={batchYear} onChange={(e) => setBatchYear(e.target.value)} className="w-20 px-2.5 py-1.5 rounded-lg border border-slate-300" />
            <input required value={batchLabel} onChange={(e) => setBatchLabel(e.target.value)} className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-300" />
            <button type="submit" className="px-3 py-1.5 rounded-lg bg-indigo-600 text-white font-semibold">Add</button>
          </form>
          <ul className="text-xs space-y-1 text-slate-600">
            {batches.map((b) => <li key={b.id}>• <strong>{b.graduationYear}</strong> — {b.label}</li>)}
          </ul>
        </div>
      </div>

      {showCreateUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleCreateUser} className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-3 text-sm">
            <h3 className="text-lg font-bold text-slate-900">Add New Account</h3>
            <input required value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Full Name" className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            <input required type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email" className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            <input required type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password" className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            <select value={role} onChange={(e) => setRole(e.target.value as RoleName)} className="w-full px-3 py-2 rounded-xl border border-slate-300">
              <option value="STUDENT">Student</option>
              <option value="ADMIN">Admin</option>
            </select>
            {role === 'STUDENT' && (
              <div className="grid grid-cols-3 gap-2 text-xs">
                <input required value={rollNumber} onChange={(e) => setRollNumber(e.target.value)} placeholder="Roll No." className="px-2 py-2 rounded-lg border border-slate-300" />
                <select value={branchId} onChange={(e) => setBranchId(Number(e.target.value))} className="px-2 py-2 rounded-lg border border-slate-300">
                  {branches.map((b) => <option key={b.id} value={b.id}>{b.code}</option>)}
                </select>
                <select value={batchId} onChange={(e) => setBatchId(Number(e.target.value))} className="px-2 py-2 rounded-lg border border-slate-300">
                  {batches.map((b) => <option key={b.id} value={b.id}>{b.graduationYear}</option>)}
                </select>
              </div>
            )}
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowCreateUser(false)} className="px-4 py-2 rounded-xl bg-slate-100">Cancel</button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 text-white font-semibold">Create</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
