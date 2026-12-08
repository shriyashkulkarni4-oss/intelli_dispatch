import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from '../state/AuthProvider';
import { NotificationProvider } from '../state/NotificationProvider';
import { AppLayout } from '../components/layout/AppLayout';
import { LoginPage } from '../pages/LoginPage';
import { SignupPage } from '../pages/SignupPage';
import { OverviewPage } from '../pages/OverviewPage';
import { SendMessagePage } from '../pages/SendMessagePage';
import { AssignRolePage } from '../pages/AssignRolePage';
import { QueueMonitorPage } from '../pages/QueueMonitorPage';
import { AnalyticsPage } from '../pages/AnalyticsPage';
import { BenchmarkLabPage } from '../pages/BenchmarkLabPage';
import { SettingsPage } from '../pages/SettingsPage';

export const AppRouter: React.FC = () => {
  const { isAuthenticated, initializing } = useAuth();

  if (initializing && !isAuthenticated) {
    return (
      <div className="min-h-screen bg-sand-bg text-sand-text-secondary flex items-center justify-center text-xs">
        Checking Firebase session...
      </div>
    );
  }

  if (!isAuthenticated) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  return (
    <NotificationProvider>
      <Routes>
        <Route path="/login" element={<Navigate to="/" replace />} />
        <Route path="/signup" element={<Navigate to="/" replace />} />
        <Route element={<AppLayout />}>
          <Route path="/" element={<OverviewPage />} />
          <Route path="/send" element={<SendMessagePage />} />
          <Route path="/contacts" element={<AssignRolePage />} />
          <Route path="/queue" element={<QueueMonitorPage />} />
          <Route path="/analytics" element={<AnalyticsPage />} />
          <Route path="/benchmark" element={<BenchmarkLabPage />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </NotificationProvider>
  );
};
