import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Briefcase,
  FileText,
  CalendarClock,
  Building2,
  Users,
  Settings,
  ShieldCheck,
  Bell,
  Megaphone,
  BarChart3,
  UserCircle,
  LogOut,
  Menu,
  X,
  GraduationCap,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { apiClient } from '../api/client';
import { RoleName } from '../types';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
  roles: RoleName[];
}

const NAV_ITEMS: NavItem[] = [
  { to: '/dashboard', label: 'Home', icon: <LayoutDashboard className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/opportunities', label: 'Jobs & Internships', icon: <Briefcase className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/applications', label: 'Applications', icon: <FileText className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/interviews', label: 'Interviews', icon: <CalendarClock className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/profile', label: 'My Profile & Resume', icon: <UserCircle className="w-4 h-4" />, roles: ['STUDENT'] },
  { to: '/students', label: 'Students', icon: <GraduationCap className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER'] },
  { to: '/companies', label: 'Companies', icon: <Building2 className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'RECRUITER'] },
  { to: '/reports', label: 'Reports', icon: <BarChart3 className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER'] },
  { to: '/announcements', label: 'Notices', icon: <Megaphone className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/notifications', label: 'Alerts', icon: <Bell className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER', 'STUDENT', 'RECRUITER'] },
  { to: '/admin/users', label: 'Users & Branches', icon: <Users className="w-4 h-4" />, roles: ['ADMIN'] },
  { to: '/admin/settings', label: 'Settings', icon: <Settings className="w-4 h-4" />, roles: ['ADMIN'] },
  { to: '/admin/audit-logs', label: 'Activity History', icon: <ShieldCheck className="w-4 h-4" />, roles: ['ADMIN', 'PLACEMENT_OFFICER'] },
];

const ROLE_DISPLAY: Record<RoleName, string> = {
  ADMIN: 'Admin',
  PLACEMENT_OFFICER: 'Admin',
  STUDENT: 'Student',
  RECRUITER: 'Recruiter',
};

export const Layout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    let active = true;
    const loadUnread = async () => {
      try {
        const res = await apiClient.get<{ unreadCount: number }>('/notifications/unread-count');
        if (active) setUnreadCount(res.data.unreadCount);
      } catch {
        // ignore
      }
    };
    if (user) void loadUnread();
    const timer = setInterval(loadUnread, 30000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [user, location.pathname]);

  if (!user) return null;

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user.role));

  return (
    <div className="min-h-screen flex bg-slate-50">
      {sidebarOpen && (
        <div className="fixed inset-0 z-30 bg-slate-900/40 lg:hidden" onClick={() => setSidebarOpen(false)} />
      )}

      <aside
        className={`fixed lg:static inset-y-0 left-0 z-40 w-64 bg-slate-900 text-slate-100 flex flex-col transition-transform duration-200 no-print ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="px-5 py-5 border-b border-slate-800 flex items-center justify-between">
          <Link to="/dashboard" className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-indigo-600 flex items-center justify-center font-bold text-white shadow">
              CP
            </div>
            <div>
              <div className="text-sm font-bold tracking-tight text-white">CampusPlace</div>
              <div className="text-[11px] text-slate-400">Placement Portal</div>
            </div>
          </Link>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden text-slate-400 hover:text-white">
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {visibleNav.map((item) => {
            const active = location.pathname === item.to || location.pathname.startsWith(item.to + '/');
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={`flex items-center justify-between px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                  active
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`}
              >
                <span className="flex items-center gap-3">
                  {item.icon}
                  {item.label}
                </span>
                {item.to === '/notifications' && unreadCount > 0 && (
                  <span className="px-2 py-0.5 text-[11px] font-bold rounded-full bg-rose-500 text-white">
                    {unreadCount}
                  </span>
                )}
              </Link>
            );
          })}
        </nav>

        <div className="p-4 border-t border-slate-800">
          <div className="px-3 py-2 rounded-xl bg-slate-800/70 mb-3">
            <div className="text-xs font-semibold text-white truncate">{user.fullName}</div>
            <div className="text-[11px] text-slate-400 truncate">{user.email}</div>
            <span className="inline-block mt-1.5 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider rounded bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
              {ROLE_DISPLAY[user.role]}
            </span>
          </div>
          <button
            onClick={() => {
              logout();
              navigate('/login');
            }}
            className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-xl text-sm font-medium text-slate-300 hover:bg-rose-600/20 hover:text-rose-300 transition-colors"
          >
            <LogOut className="w-4 h-4" />
            Sign Out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 bg-white border-b border-slate-200 px-4 lg:px-8 h-16 flex items-center justify-between no-print">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
            >
              <Menu className="w-5 h-5" />
            </button>
            <h1 className="text-sm font-semibold text-slate-600 hidden sm:block">
              Campus Internship &amp; Placement Portal
            </h1>
          </div>
          <div className="flex items-center gap-3">
            <Link
              to="/notifications"
              className="relative p-2 rounded-xl text-slate-600 hover:bg-slate-100 transition-colors"
              title="Alerts"
            >
              <Bell className="w-5 h-5" />
              {unreadCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 w-5 h-5 flex items-center justify-center text-[10px] font-bold bg-rose-600 text-white rounded-full">
                  {unreadCount > 9 ? '9+' : unreadCount}
                </span>
              )}
            </Link>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-8 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  );
};
