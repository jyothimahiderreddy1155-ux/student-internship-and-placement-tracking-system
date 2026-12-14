import React, { useEffect, useState } from 'react';
import { Save } from 'lucide-react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { PlatformSettingItem } from '../types';

const SETTING_LABELS: Record<string, string> = {
  institution_name: 'College Name',
  institution_timezone: 'Time Zone',
  max_resume_size_mb: 'Max Resume File Size (MB)',
  single_offer_policy_enabled: 'One-Job Limit Enabled (true / false)',
  dream_offer_ctc_multiplier: 'Higher Salary Multiplier for Second Job',
  reschedule_notice_hours: 'Hours Notice Before Changing Interview',
};

export const AdminSettingsPage: React.FC = () => {
  const { showToast } = useToast();
  const [settings, setSettings] = useState<PlatformSettingItem[]>([]);
  const [values, setValues] = useState<Record<string, string>>({});

  useEffect(() => {
    apiClient
      .get<PlatformSettingItem[]>('/admin/settings')
      .then((res) => {
        setSettings(res.data);
        const map: Record<string, string> = {};
        res.data.forEach((s) => {
          map[s.settingKey] = s.settingValue;
        });
        setValues(map);
      })
      .catch((err) => showToast(getApiErrorMessage(err), 'error'));
  }, [showToast]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await apiClient.put<PlatformSettingItem[]>('/admin/settings', values);
      setSettings(res.data);
      showToast('Settings saved!', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">College Rules &amp; Settings</h1>
        <p className="text-sm text-slate-500">Adjust job offer limits, resume size limit, and college display info.</p>
      </div>

      <form onSubmit={handleSave} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
        {settings.map((s) => (
          <div key={s.settingKey} className="grid grid-cols-1 sm:grid-cols-2 gap-3 items-center border-b border-slate-100 pb-3 last:border-none">
            <div>
              <div className="text-sm font-semibold text-slate-900">{SETTING_LABELS[s.settingKey] || s.settingKey}</div>
              <div className="text-xs text-slate-500">{s.description}</div>
            </div>
            <input
              value={values[s.settingKey] ?? ''}
              onChange={(e) => setValues((prev) => ({ ...prev, [s.settingKey]: e.target.value }))}
              className="px-3 py-2 rounded-xl border border-slate-300 text-sm"
            />
          </div>
        ))}
        <button type="submit" className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 text-white text-sm font-semibold">
          <Save className="w-4 h-4" /> Save Settings
        </button>
      </form>
    </div>
  );
};
