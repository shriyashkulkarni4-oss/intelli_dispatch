import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { ThemeProvider } from '../state/ThemeProvider';
import { AuthProvider } from '../state/AuthProvider';
import { AppRouter } from './router';

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <ThemeProvider>
        <AuthProvider>
          <AppRouter />
        </AuthProvider>
      </ThemeProvider>
    </BrowserRouter>
  );
};
