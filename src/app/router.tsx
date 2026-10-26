import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { AppLayout } from '../components/layout/AppLayout';
import { OverviewPage } from '../pages/OverviewPage';
import { NotificationsPage } from '../pages/NotificationsPage';
import { SubmitNotificationPage } from '../pages/SubmitNotificationPage';
import { QueueMonitorPage } from '../pages/QueueMonitorPage';
import { AnalyticsPage } from '../pages/AnalyticsPage';
import { BenchmarkLabPage } from '../pages/BenchmarkLabPage';
import { SettingsPage } from '../pages/SettingsPage';

export const AppRouter: React.FC = () => {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path="/" element={<OverviewPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/submit" element={<SubmitNotificationPage />} />
        <Route path="/queue" element={<QueueMonitorPage />} />
        <Route path="/analytics" element={<AnalyticsPage />} />
        <Route path="/benchmark" element={<BenchmarkLabPage />} />
        <Route path="/settings" element={<SettingsPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
};
