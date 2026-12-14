import React from 'react';

export const LoadingCards: React.FC<{ count?: number }> = ({ count = 4 }) => (
  <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 animate-pulse">
    {Array.from({ length: count }).map((_, i) => (
      <div key={i} className="h-28 bg-white border border-slate-200 rounded-2xl p-5">
        <div className="h-3 w-24 bg-slate-200 rounded mb-3" />
        <div className="h-7 w-16 bg-slate-200 rounded mb-2" />
        <div className="h-2.5 w-32 bg-slate-100 rounded" />
      </div>
    ))}
  </div>
);
