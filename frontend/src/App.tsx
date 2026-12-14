import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { ErrorBoundary } from './components/ErrorBoundary';
import { ProtectedRoute } from './components/ProtectedRoute';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { DashboardPage } from './pages/DashboardPage';
import { OpportunitiesPage } from './pages/OpportunitiesPage';
import { ApplicationsPage } from './pages/ApplicationsPage';
import { InterviewsPage } from './pages/InterviewsPage';
import { StudentProfilePage } from './pages/StudentProfilePage';
import { CompaniesPage } from './pages/CompaniesPage';
import { StudentsDirectoryPage } from './pages/StudentsDirectoryPage';
import { ReportsPage } from './pages/ReportsPage';
import { AnnouncementsPage } from './pages/AnnouncementsPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { AdminUsersPage } from './pages/AdminUsersPage';
import { AdminSettingsPage } from './pages/AdminSettingsPage';
import { AuditLogsPage } from './pages/AuditLogsPage';
import { RoleName } from './types';

const GuardedLayout: React.FC<{ roles?: RoleName[]; children: React.ReactNode }> = ({ roles, children }) => (
  <ProtectedRoute allowedRoles={roles}>
    <Layout>{children}</Layout>
  </ProtectedRoute>
);

export function App() {
  return (
    <ErrorBoundary>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />

              <Route path="/dashboard" element={<GuardedLayout><DashboardPage /></GuardedLayout>} />
              <Route path="/opportunities" element={<GuardedLayout><OpportunitiesPage /></GuardedLayout>} />
              <Route path="/applications" element={<GuardedLayout><ApplicationsPage /></GuardedLayout>} />
              <Route path="/interviews" element={<GuardedLayout><InterviewsPage /></GuardedLayout>} />
              <Route path="/announcements" element={<GuardedLayout><AnnouncementsPage /></GuardedLayout>} />
              <Route path="/notifications" element={<GuardedLayout><NotificationsPage /></GuardedLayout>} />

              <Route path="/profile" element={<GuardedLayout roles={['STUDENT']}><StudentProfilePage /></GuardedLayout>} />
              <Route path="/companies" element={<GuardedLayout roles={['ADMIN', 'PLACEMENT_OFFICER', 'RECRUITER']}><CompaniesPage /></GuardedLayout>} />
              <Route path="/students" element={<GuardedLayout roles={['ADMIN', 'PLACEMENT_OFFICER']}><StudentsDirectoryPage /></GuardedLayout>} />
              <Route path="/reports" element={<GuardedLayout roles={['ADMIN', 'PLACEMENT_OFFICER']}><ReportsPage /></GuardedLayout>} />

              <Route path="/admin/users" element={<GuardedLayout roles={['ADMIN']}><AdminUsersPage /></GuardedLayout>} />
              <Route path="/admin/settings" element={<GuardedLayout roles={['ADMIN']}><AdminSettingsPage /></GuardedLayout>} />
              <Route path="/admin/audit-logs" element={<GuardedLayout roles={['ADMIN', 'PLACEMENT_OFFICER']}><AuditLogsPage /></GuardedLayout>} />

              <Route path="*" element={<Navigate to="/dashboard" replace />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ErrorBoundary>
  );
}

export default App;
