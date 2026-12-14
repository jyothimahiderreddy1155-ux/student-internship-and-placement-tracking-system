import React, { useCallback, useEffect, useState } from 'react';
import { Upload, Star, Trash2, Download, Plus, CheckCircle2 } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { StudentProfileResponse } from '../types';
import { StatusBadge } from '../components/StatusBadge';
import { LoadingCards } from '../components/Skeleton';

export const StudentProfilePage: React.FC = () => {
  const { showToast } = useToast();
  const [profile, setProfile] = useState<StudentProfileResponse | null>(null);
  const [loading, setLoading] = useState(true);

  const [tenth, setTenth] = useState('');
  const [twelfth, setTwelfth] = useState('');
  const [cgpa, setCgpa] = useState('');
  const [activeBacklogs, setActiveBacklogs] = useState('0');
  const [totalBacklogs, setTotalBacklogs] = useState('0');

  const [skillName, setSkillName] = useState('');
  const [skillLevel, setSkillLevel] = useState('INTERMEDIATE');
  const [projectTitle, setProjectTitle] = useState('');
  const [projectStack, setProjectStack] = useState('');
  const [certTitle, setCertTitle] = useState('');
  const [certOrg, setCertOrg] = useState('');

  const [resumeTitle, setResumeTitle] = useState('');
  const [resumeFile, setResumeFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<StudentProfileResponse>('/students/me');
      setProfile(res.data);
      if (res.data.academics) {
        setTenth(res.data.academics.tenthPercentage != null ? String(res.data.academics.tenthPercentage) : '');
        setTwelfth(res.data.academics.twelfthOrDiplomaPercentage != null ? String(res.data.academics.twelfthOrDiplomaPercentage) : '');
        setCgpa(res.data.academics.cgpa != null ? String(res.data.academics.cgpa) : '');
        setActiveBacklogs(res.data.academics.activeBacklogs != null ? String(res.data.academics.activeBacklogs) : '0');
        setTotalBacklogs(res.data.academics.totalBacklogs != null ? String(res.data.academics.totalBacklogs) : '0');
      }
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    void load();
  }, [load]);

  const saveAcademics = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!profile) return;
    try {
      await apiClient.put(`/students/${profile.id}/academics`, {
        tenthPercentage: tenth ? Number(tenth) : null,
        twelfthOrDiplomaPercentage: twelfth ? Number(twelfth) : null,
        cgpa: cgpa ? Number(cgpa) : null,
        activeBacklogs: activeBacklogs !== '' ? Number(activeBacklogs) : null,
        totalBacklogs: totalBacklogs !== '' ? Number(totalBacklogs) : null,
      });
      showToast('Marks saved and job matches updated!', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const addSkill = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/students/me/skills', { skillName, proficiencyLevel: skillLevel });
      setSkillName('');
      showToast('Skill added!', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const deleteSkill = async (id: number) => {
    try {
      await apiClient.delete(`/students/me/skills/${id}`);
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const addProject = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/students/me/projects', { title: projectTitle, techStack: projectStack });
      setProjectTitle('');
      setProjectStack('');
      showToast('Project added!', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const addCert = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/students/me/certifications', { title: certTitle, issuingOrganization: certOrg });
      setCertTitle('');
      setCertOrg('');
      showToast('Certificate added!', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleUploadResume = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!resumeFile) return;
    setUploading(true);
    try {
      const fd = new FormData();
      fd.append('file', resumeFile);
      if (resumeTitle) fd.append('title', resumeTitle);
      await apiClient.post('/resumes', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      showToast('Resume uploaded!', 'success');
      setResumeTitle('');
      setResumeFile(null);
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setUploading(false);
    }
  };

  const setPrimaryResume = async (id: number) => {
    try {
      await apiClient.patch(`/resumes/${id}/primary`);
      showToast('Default resume updated', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const deleteResume = async (id: number) => {
    try {
      await apiClient.delete(`/resumes/${id}`);
      showToast('Resume removed', 'success');
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const downloadResume = async (id: number, filename: string) => {
    try {
      const res = await apiClient.get(`/resumes/${id}/download`, { responseType: 'blob' });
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

  if (loading || !profile) return <LoadingCards count={3} />;

  return (
    <div className="space-y-6">
      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 flex-wrap">
            <h1 className="text-2xl font-bold text-slate-900">{profile.fullName}</h1>
            <StatusBadge status={profile.placementStatus} />
          </div>
          <p className="text-sm text-slate-500 mt-1">
            {profile.rollNumber} • {profile.branchName} ({profile.branchCode}) • Passout {profile.graduationYear}
          </p>
        </div>
        <div className="text-right">
          <div className="text-xs font-semibold text-slate-500">Profile Completed</div>
          <div className="text-2xl font-bold text-indigo-600">{profile.profileCompletionPercent}%</div>
          <div className="w-40 h-2 bg-slate-100 rounded-full overflow-hidden mt-1">
            <div className="h-full bg-indigo-600" style={{ width: `${profile.profileCompletionPercent}%` }} />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Marks & Grades */}
        <form onSubmit={saveAcademics} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-slate-900">Your Marks &amp; Grades</h2>
            {profile.academics?.isVerified ? (
              <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700">
                <CheckCircle2 className="w-4 h-4" /> Approved by Admin
              </span>
            ) : (
              <span className="text-xs font-semibold text-amber-700">Waiting for Admin check</span>
            )}
          </div>
          <div className="grid grid-cols-2 gap-3 text-sm">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">10th Marks (%)</label>
              <input type="number" step="0.01" value={tenth} onChange={(e) => setTenth(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">12th / Diploma (%)</label>
              <input type="number" step="0.01" value={twelfth} onChange={(e) => setTwelfth(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">College CGPA (out of 10)</label>
              <input type="number" step="0.01" value={cgpa} onChange={(e) => setCgpa(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Current Backlogs</label>
                <input type="number" min={0} value={activeBacklogs} onChange={(e) => setActiveBacklogs(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Past Backlogs</label>
                <input type="number" min={0} value={totalBacklogs} onChange={(e) => setTotalBacklogs(e.target.value)} className="w-full px-3 py-2 rounded-xl border border-slate-300" />
              </div>
            </div>
          </div>
          <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-semibold">
            Save Marks &amp; Check Jobs
          </button>
        </form>

        {/* Resume Upload */}
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
          <h2 className="text-base font-bold text-slate-900">Your PDF Resumes</h2>
          <form onSubmit={handleUploadResume} className="space-y-3 bg-slate-50 p-4 rounded-xl border border-slate-200">
            <input
              value={resumeTitle}
              onChange={(e) => setResumeTitle(e.target.value)}
              placeholder="Name your resume (e.g., My Software Resume)"
              className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
            />
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                type="file"
                accept="application/pdf"
                required
                onChange={(e) => setResumeFile(e.target.files?.[0] || null)}
                className="flex-1 text-xs"
              />
              <button
                type="submit"
                disabled={uploading || !resumeFile}
                className="inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 text-white text-xs font-semibold disabled:opacity-50"
              >
                <Upload className="w-3.5 h-3.5" />
                {uploading ? 'Uploading...' : 'Upload PDF'}
              </button>
            </div>
          </form>

          <div className="space-y-2">
            {profile.resumes.map((r) => (
              <div key={r.id} className="flex items-center justify-between p-3 rounded-xl border border-slate-200 text-xs">
                <div>
                  <div className="font-semibold text-slate-900 flex items-center gap-1.5">
                    {r.title}
                    {r.isPrimary && <span className="px-2 py-0.5 rounded bg-indigo-50 text-indigo-700">Default</span>}
                  </div>
                  <div className="text-slate-500">{r.originalFilename} • {(r.fileSizeBytes / 1024).toFixed(1)} KB</div>
                </div>
                <div className="flex items-center gap-2">
                  {!r.isPrimary && (
                    <button onClick={() => setPrimaryResume(r.id)} className="text-amber-600 hover:text-amber-700" title="Make Default">
                      <Star className="w-4 h-4" />
                    </button>
                  )}
                  <button onClick={() => downloadResume(r.id, r.originalFilename)} className="text-indigo-600 hover:text-indigo-700" title="Download">
                    <Download className="w-4 h-4" />
                  </button>
                  <button onClick={() => deleteResume(r.id)} className="text-rose-600 hover:text-rose-700" title="Remove">
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Skills, Projects, Certificates */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Skills</h3>
          <form onSubmit={addSkill} className="flex gap-2">
            <input required value={skillName} onChange={(e) => setSkillName(e.target.value)} placeholder="e.g. Java, Python" className="flex-1 px-3 py-1.5 rounded-xl border border-slate-300 text-xs" />
            <select value={skillLevel} onChange={(e) => setSkillLevel(e.target.value)} className="px-2 py-1.5 rounded-xl border border-slate-300 text-xs">
              <option value="BEGINNER">Basic</option>
              <option value="INTERMEDIATE">Good</option>
              <option value="ADVANCED">Expert</option>
            </select>
            <button type="submit" className="p-2 rounded-xl bg-indigo-600 text-white"><Plus className="w-4 h-4" /></button>
          </form>
          <div className="flex flex-wrap gap-2">
            {profile.skills.map((s) => (
              <span key={s.id} className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-slate-100 text-xs font-medium">
                {s.skillName}
                <button onClick={() => deleteSkill(s.id)} className="text-slate-400 hover:text-rose-600">×</button>
              </span>
            ))}
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Projects</h3>
          <form onSubmit={addProject} className="space-y-2">
            <input required value={projectTitle} onChange={(e) => setProjectTitle(e.target.value)} placeholder="Project name" className="w-full px-3 py-1.5 rounded-xl border border-slate-300 text-xs" />
            <div className="flex gap-2">
              <input value={projectStack} onChange={(e) => setProjectStack(e.target.value)} placeholder="Tools used" className="flex-1 px-3 py-1.5 rounded-xl border border-slate-300 text-xs" />
              <button type="submit" className="px-3 py-1.5 rounded-xl bg-indigo-600 text-white text-xs font-semibold">Add</button>
            </div>
          </form>
          <div className="space-y-2 text-xs">
            {profile.projects.map((p) => (
              <div key={p.id} className="p-2.5 rounded-xl bg-slate-50 border border-slate-200">
                <div className="font-semibold text-slate-900">{p.title}</div>
                <div className="text-slate-500">{p.techStack}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Certificates</h3>
          <form onSubmit={addCert} className="space-y-2">
            <input required value={certTitle} onChange={(e) => setCertTitle(e.target.value)} placeholder="Certificate name" className="w-full px-3 py-1.5 rounded-xl border border-slate-300 text-xs" />
            <div className="flex gap-2">
              <input required value={certOrg} onChange={(e) => setCertOrg(e.target.value)} placeholder="Issued by" className="flex-1 px-3 py-1.5 rounded-xl border border-slate-300 text-xs" />
              <button type="submit" className="px-3 py-1.5 rounded-xl bg-indigo-600 text-white text-xs font-semibold">Add</button>
            </div>
          </form>
          <div className="space-y-2 text-xs">
            {profile.certifications.map((c) => (
              <div key={c.id} className="p-2.5 rounded-xl bg-slate-50 border border-slate-200">
                <div className="font-semibold text-slate-900">{c.title}</div>
                <div className="text-slate-500">{c.issuingOrganization}</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
