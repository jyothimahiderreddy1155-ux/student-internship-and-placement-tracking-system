import React, { useEffect, useState } from 'react';
import { apiClient, getApiErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import { AuditLogItem } from '../types';

export const AuditLogsPage: React.FC = () => {
  const { showToast } = useToast();
  const [logs, setLogs] = useState<AuditLogItem[]>([]);

  useEffect(() => {
    apiClient
      .get<{ content: AuditLogItem[] }>('/admin/audit-logs?page=0&size=50')
      .then((res) => setLogs(res.data.content || []))
      .catch((err) => showToast(getApiErrorMessage(err), 'error'));
  }, [showToast]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Activity History</h1>
        <p className="text-sm text-slate-500">Record of important changes made across jobs, approvals, and interviews.</p>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 text-slate-500 border-b border-slate-200">
            <tr>
              <th className="py-3 px-4">When</th>
              <th className="py-3 px-4">Who</th>
              <th className="py-3 px-4">What Changed</th>
              <th className="py-3 px-4">Item</th>
              <th className="py-3 px-4">Details</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {logs.map((l) => (
              <tr key={l.id}>
                <td className="py-2.5 px-4 text-slate-500 whitespace-nowrap">{new Date(l.createdAt).toLocaleString()}</td>
                <td className="py-2.5 px-4 font-medium">{l.actorEmail || 'System'}</td>
                <td className="py-2.5 px-4 font-semibold text-indigo-700">{l.action.replace(/_/g, ' ')}</td>
                <td className="py-2.5 px-4">{l.entityType.replace(/_/g, ' ')} #{l.entityId}</td>
                <td className="py-2.5 px-4 text-slate-600">
                  {l.beforeSummary ? `${l.beforeSummary} → ` : ''}
                  {l.afterSummary || '—'}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
