import React, { createContext, useContext, useEffect, useState } from 'react';
import {
  createUserWithEmailAndPassword,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut,
  updateProfile,
} from 'firebase/auth';
import { api } from '../services/api';
import { authPersistenceReady, firebaseAuth } from '../lib/firebase';

export interface AuthUser {
  uid: string;
  name: string;
  email: string;
  role: string;
}

interface AuthContextType {
  user: AuthUser | null;
  isAuthenticated: boolean;
  initializing: boolean;
  login: (email: string, password: string) => Promise<void>;
  signup: (name: string, email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AUTH_STORAGE_KEY = 'intellidispatch_auth_user_v4';

const AuthContext = createContext<AuthContextType | undefined>(undefined);

function deriveNameFromEmail(email: string): string {
  const prefix = email.split('@')[0] || 'User';
  const cleaned = prefix
    .replace(/[._-]+/g, ' ')
    .replace(/\b\w/g, c => c.toUpperCase())
    .trim();
  return cleaned || 'User';
}

function readStoredUser(): AuthUser | null {
  try {
    const raw = sessionStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (
      parsed &&
      typeof parsed.uid === 'string' &&
      parsed.uid.trim() &&
      typeof parsed.email === 'string' &&
      parsed.email.trim()
    ) {
      return parsed as AuthUser;
    }
  } catch {
    // ignore storage errors
  }
  return null;
}

function formatFirebaseAuthError(error: unknown): string {
  const code =
    typeof error === 'object' && error !== null && 'code' in error
      ? String((error as { code?: unknown }).code || '')
      : '';

  switch (code) {
    case 'auth/configuration-not-found':
    case 'auth/operation-not-allowed':
      return 'Firebase Email/Password authentication is not enabled yet. In Firebase Console (intellidispatch-ba51a), open Build -> Authentication -> Get started -> enable Email/Password.';
    case 'auth/email-already-in-use':
      return 'An account with this email already exists. Please sign in instead.';
    case 'auth/invalid-credential':
    case 'auth/wrong-password':
    case 'auth/user-not-found':
      return 'Invalid email or password. Create an account on Sign Up if you are new.';
    case 'auth/weak-password':
      return 'Password must be at least 6 characters long.';
    case 'auth/invalid-email':
      return 'Please enter a valid email address.';
    case 'auth/too-many-requests':
      return 'Too many failed attempts. Please wait a moment and try again.';
    case 'auth/network-request-failed':
      return 'Network error while contacting Firebase Authentication.';
    default:
      return error instanceof Error ? error.message : 'Authentication failed.';
  }
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthUser | null>(() => readStoredUser());
  const [initializing, setInitializing] = useState(true);

  const persistUser = (next: AuthUser | null) => {
    setUser(next);
    try {
      if (next) {
        sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(next));
      } else {
        sessionStorage.removeItem(AUTH_STORAGE_KEY);
      }
    } catch {
      // ignore storage errors
    }
  };

  useEffect(() => {
    let active = true;
    let unsubscribe: (() => void) | undefined;

    authPersistenceReady.finally(() => {
      if (!active) return;
      unsubscribe = onAuthStateChanged(firebaseAuth, fbUser => {
        if (!active) return;
        if (fbUser && fbUser.email) {
          const cleanEmail = fbUser.email.trim().toLowerCase();
          setUser(prev => {
            const preferredName =
              fbUser.displayName?.trim() ||
              (prev && prev.email === cleanEmail ? prev.name : '') ||
              deriveNameFromEmail(cleanEmail);
            const nextUser: AuthUser = {
              uid: fbUser.uid,
              name: preferredName,
              email: cleanEmail,
              role: 'Workspace Member',
            };
            try {
              sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextUser));
            } catch {
              // ignore storage errors
            }
            return nextUser;
          });
        } else {
          persistUser(null);
        }
        setInitializing(false);
      });
    });

    return () => {
      active = false;
      if (unsubscribe) unsubscribe();
    };
  }, []);

  useEffect(() => {
    if (user) {
      api.registerWorkspaceUser({ name: user.name, email: user.email }).catch(() => {});
    }
  }, [user]);

  const login = async (email: string, password: string) => {
    const cleanEmail = email.trim().toLowerCase();
    try {
      await authPersistenceReady;
      const cred = await signInWithEmailAndPassword(firebaseAuth, cleanEmail, password);
      const displayName =
        cred.user.displayName?.trim() || deriveNameFromEmail(cleanEmail);
      const nextUser: AuthUser = {
        uid: cred.user.uid,
        name: displayName,
        email: cleanEmail,
        role: 'Workspace Member',
      };
      persistUser(nextUser);
      await api.registerWorkspaceUser({ name: displayName, email: cleanEmail }).catch(() => {});
    } catch (err) {
      throw new Error(formatFirebaseAuthError(err));
    }
  };

  const signup = async (name: string, email: string, password: string) => {
    const cleanName = name.trim();
    const cleanEmail = email.trim().toLowerCase();
    try {
      await authPersistenceReady;
      const cred = await createUserWithEmailAndPassword(firebaseAuth, cleanEmail, password);
      if (cleanName) {
        await updateProfile(cred.user, { displayName: cleanName });
      }
      const finalName = cleanName || deriveNameFromEmail(cleanEmail);
      const nextUser: AuthUser = {
        uid: cred.user.uid,
        name: finalName,
        email: cleanEmail,
        role: 'Workspace Member',
      };
      persistUser(nextUser);
      await api.registerWorkspaceUser({ name: finalName, email: cleanEmail }).catch(() => {});
    } catch (err) {
      throw new Error(formatFirebaseAuthError(err));
    }
  };

  const logout = async () => {
    try {
      await signOut(firebaseAuth);
    } finally {
      persistUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: user !== null,
        initializing,
        login,
        signup,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextType {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
