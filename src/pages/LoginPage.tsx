import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Lock, Mail, ShieldCheck, UserPlus } from 'lucide-react';
import { useAuth } from '../state/AuthProvider';
import { AuthShell } from '../components/auth/AuthShell';

export const LoginPage: React.FC = () => {
  const { login } = useAuth();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !email.includes('@')) {
      setError('Please enter a valid email address.');
      return;
    }
    if (!password) {
      setError('Please enter your password.');
      return;
    }

    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthShell>
      <div className="w-full max-w-md mx-auto my-8 space-y-5">
        <div className="space-y-1.5">
          <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-sand-accent">
            <ShieldCheck className="w-3.5 h-3.5" /> Firebase Authentication
          </span>
          <h2 className="text-2xl font-bold text-sand-text">Sign in to IntelliDispatch</h2>
          <p className="text-xs text-sand-text-secondary">
            Sign in with your Firebase account to access your Priority Inbox, assign contact roles, and message across apps.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle space-y-4"
        >
          <div>
            <label className="block text-xs font-semibold text-sand-text mb-1.5">
              Email Address
            </label>
            <div className="relative">
              <Mail className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
              <input
                type="email"
                value={email}
                onChange={e => setEmail(e.target.value)}
                placeholder="you@example.com"
                autoComplete="email"
                required
                className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-sand-text mb-1.5">
              Password
            </label>
            <div className="relative">
              <Lock className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
              <input
                type="password"
                value={password}
                onChange={e => setPassword(e.target.value)}
                placeholder="Enter your password"
                autoComplete="current-password"
                required
                className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
              />
            </div>
          </div>

          {error && (
            <div className="p-2.5 rounded-lg bg-rose-500/10 border border-rose-500/30 text-xs text-rose-700 dark:text-rose-300">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={submitting}
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90 disabled:opacity-60 transition-opacity shadow-sm"
          >
            {submitting ? 'Signing in...' : 'Sign In to Workspace'}
            <ArrowRight className="w-4 h-4" />
          </button>

          <div className="pt-2 border-t border-sand-border text-center text-xs text-sand-text-secondary">
            Don&apos;t have an account yet?{' '}
            <Link
              to="/signup"
              className="inline-flex items-center gap-1 font-semibold text-sand-accent hover:underline"
            >
              <UserPlus className="w-3.5 h-3.5" />
              Create an account
            </Link>
          </div>
        </form>
      </div>
    </AuthShell>
  );
};
