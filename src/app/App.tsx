import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { ThemeProvider } from '../state/ThemeProvider';
import { NotificationProvider } from '../state/NotificationProvider';
import { AppRouter } from './router';

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <ThemeProvider>
        <NotificationProvider>
          <AppRouter />
        </NotificationProvider>
      </ThemeProvider>
    </BrowserRouter>
  );
};
