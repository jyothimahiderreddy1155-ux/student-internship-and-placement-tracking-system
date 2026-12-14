import React from 'react';
import { Inbox } from 'lucide-react';

export const EmptyState: React.FC<{
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ title, description, action }) => (
  <div className="flex flex-col items-center justify-center text-center py-12 px-6 bg-white rounded-2xl border border-dashed border-slate-300">
    <div className="p-3 rounded-full bg-slate-100 text-slate-500 mb-3">
      <Inbox className="w-6 h-6" />
    </div>
    <h3 className="text-base font-semibold text-slate-900">{title}</h3>
    <p className="text-sm text-slate-500 mt-1 max-w-md">{description}</p>
    {action && <div className="mt-4">{action}</div>}
  </div>
);
