import React, { useCallback, useEffect, useState } from 'react';
import { Megaphone, Pin, Plus, Trash2 } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { AnnouncementItem } from '../types';
import { EmptyState } from '../components/EmptyState';

export const AnnouncementsPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [items, setItems] = useState<AnnouncementItem[]>([]);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [targetRole, setTargetRole] = useState('');
  const [pinned, setPinned] = useState(false);

  const canPost = user?.role === 'PLACEMENT_OFFICER' || user?.role === 'ADMIN';

  const load = useCallback(async () => {
    try {
      const res = await apiClient.get<AnnouncementItem[]>('/announcements');
      setItems(res.data);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  }, [showToast]);

  useEffect(() => {
    void load();
  }, [load]);

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiClient.post('/announcements', {
        title,
        content,
        targetRole: targetRole || null,
        pinned,
      });
      showToast('Notice posted and sent to users!', 'success');
      setTitle('');
      setContent('');
      setTargetRole('');
      setPinned(false);
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await apiClient.delete(`/announcements/${id}`);
      await load();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Campus Notices</h1>
        <p className="text-sm text-slate-500">Important dates, job talk updates, and placement rules.</p>
      </div>

      {canPost && (
        <form onSubmit={handlePublish} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
            <Plus className="w-4 h-4 text-indigo-600" /> Post a New Notice
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-sm">
            <input required value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Notice headline" className="sm:col-span-2 px-3 py-2 rounded-xl border border-slate-300" />
            <select value={targetRole} onChange={(e) => setTargetRole(e.target.value)} className="px-3 py-2 rounded-xl border border-slate-300 bg-white">
              <option value="">Everyone</option>
              <option value="STUDENT">Students Only</option>
            </select>
          </div>
          <textarea required rows={3} value={content} onChange={(e) => setContent(e.target.value)} placeholder="Write the notice details..." className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm" />
          <div className="flex items-center justify-between">
            <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
              <input type="checkbox" checked={pinned} onChange={(e) => setPinned(e.target.checked)} />
              Keep at top
            </label>
            <button type="submit" className="px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold">
              Post Notice
            </button>
          </div>
        </form>
      )}

      {items.length === 0 ? (
        <EmptyState title="No notices yet" description="No placement notices have been posted." />
      ) : (
        <div className="space-y-3">
          {items.map((a) => (
            <div key={a.id} className={`bg-white rounded-2xl border p-5 shadow-sm ${a.isPinned ? 'border-indigo-300 bg-indigo-50/20' : 'border-slate-200'}`}>
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-2">
                  <Megaphone className="w-4 h-4 text-indigo-600" />
                  <h3 className="font-bold text-slate-900">{a.title}</h3>
                  {a.isPinned && (
                    <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-700 text-[11px] font-semibold">
                      <Pin className="w-3 h-3" /> Pinned
                    </span>
                  )}
                </div>
                {canPost && (
                  <button onClick={() => handleDelete(a.id)} className="text-slate-400 hover:text-rose-600">
                    <Trash2 className="w-4 h-4" />
                  </button>
                )}
              </div>
              <p className="text-sm text-slate-700 mt-2 whitespace-pre-line">{a.content}</p>
              <div className="text-xs text-slate-400 mt-3">
                Posted by {a.createdBy?.fullName || 'Admin'} • {new Date(a.createdAt).toLocaleString()}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
