import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { GraduationCap, Lock, Mail, ArrowRight, Shield, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getApiErrorMessage } from '../api/client';

const QUICK_ACCOUNTS = [
  {
    label: 'Admin Login',
    subtitle: 'Manage jobs, students & interviews',
    email: 'admin@campusplace.edu',
    icon: <Shield className="w-4 h-4 text-indigo-200" />,
  },
  {
    label: 'Student Login',
    subtitle: 'Check jobs, resume & interviews',
    email: 'aarav.sharma@student.edu',
    icon: <User className="w-4 h-4 text-indigo-200" />,
  },
];

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const u = await login(email, password);
      showToast(`Welcome, ${u.fullName}!`, 'success');
      navigate('/dashboard');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-4">
      <div className="max-w-4xl w-full grid grid-cols-1 md:grid-cols-2 bg-white rounded-3xl overflow-hidden shadow-2xl">
        <div className="bg-gradient-to-br from-indigo-700 via-indigo-800 to-slate-900 p-8 text-white flex flex-col justify-between">
          <div>
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 text-indigo-100 text-xs font-semibold mb-6">
              <GraduationCap className="w-4 h-4" />
              College Placement Portal
            </div>
            <h1 className="text-3xl font-bold tracking-tight">CampusPlace</h1>
            <p className="mt-3 text-sm text-indigo-100 leading-relaxed">
              A simple place for students to check which jobs they qualify for, apply with their resume,
              and track interview timings — and for admins to run campus placements smoothly.
            </p>
          </div>

          <div className="mt-8 space-y-2.5">
            <div className="text-xs font-semibold uppercase tracking-wider text-indigo-200">
              One-Click Demo Sign In (Password: Password@123)
            </div>
            <div className="grid grid-cols-1 gap-2">
              {QUICK_ACCOUNTS.map((acc) => (
                <button
                  key={acc.email}
                  type="button"
                  onClick={() => {
                    setEmail(acc.email);
                    setPassword('Password@123');
                  }}
                  className="flex items-center gap-3 text-left px-3.5 py-2.5 rounded-xl bg-white/10 hover:bg-white/20 border border-white/15 transition-colors"
                >
                  <div className="p-2 rounded-lg bg-white/10">{acc.icon}</div>
                  <div>
                    <div className="text-sm font-semibold text-white">{acc.label}</div>
                    <div className="text-xs text-indigo-200">{acc.subtitle}</div>
                  </div>
                </button>
              ))}
            </div>
          </div>
        </div>

        <div className="p-8 md:p-10 flex flex-col justify-center">
          <h2 className="text-2xl font-bold text-slate-900">Sign In</h2>
          <p className="text-sm text-slate-500 mt-1">Sign in with your Admin or Student account.</p>

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Email</label>
              <div className="relative">
                <Mail className="w-4 h-4 text-slate-400 absolute left-3 top-3" />
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@college.edu"
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Password</label>
              <div className="relative">
                <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-3" />
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter your password"
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-semibold text-sm flex items-center justify-center gap-2 transition-colors disabled:opacity-50"
            >
              {submitting ? 'Signing in...' : 'Sign In'}
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-slate-600">
            New student?{' '}
            <Link to="/register" className="font-semibold text-indigo-600 hover:text-indigo-700">
              Create a student account
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};
