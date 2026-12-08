import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Lock, LogIn, Mail, UserCheck, UserPlus } from 'lucide-react';
import { useAuth } from '../state/AuthProvider';
import { AuthShell } from '../components/auth/AuthShell';

export const SignupPage: React.FC = () => {
  const { signup } = useAuth();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setError('Please enter your full name.');
      return;
    }
    if (!email.trim() || !email.includes('@')) {
      setError('Please enter a valid email address.');
      return;
    }
    if (password.length < 6) {
      setError('Password must be at least 6 characters long.');
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setError(null);
    setSubmitting(true);
    try {
      await signup(name, email, password);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create account.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthShell>
      <div className="w-full max-w-md mx-auto my-8 space-y-5">
        <div className="space-y-1.5">
          <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-sand-accent">
            <UserPlus className="w-3.5 h-3.5" /> Create Firebase Account
          </span>
          <h2 className="text-2xl font-bold text-sand-text">Sign up for IntelliDispatch</h2>
          <p className="text-xs text-sand-text-secondary">
            Register once with Firebase Authentication. Your profile will appear in the workspace directory so contacts can message you.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle space-y-4"
        >
          <div>
            <label className="block text-xs font-semibold text-sand-text mb-1.5">
              Full Name
            </label>
            <div className="relative">
              <UserCheck className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
              <input
                type="text"
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="Parth Sharma"
                autoComplete="name"
                required
                className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
              />
            </div>
          </div>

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

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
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
                  placeholder="Min 6 characters"
                  autoComplete="new-password"
                  required
                  className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-sand-text mb-1.5">
                Confirm Password
              </label>
              <div className="relative">
                <Lock className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
                <input
                  type="password"
                  value={confirmPassword}
                  onChange={e => setConfirmPassword(e.target.value)}
                  placeholder="Repeat password"
                  autoComplete="new-password"
                  required
                  className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
                />
              </div>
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
            {submitting ? 'Creating Account...' : 'Create Account'}
            <ArrowRight className="w-4 h-4" />
          </button>

          <div className="pt-2 border-t border-sand-border text-center text-xs text-sand-text-secondary">
            Already have an account?{' '}
            <Link
              to="/login"
              className="inline-flex items-center gap-1 font-semibold text-sand-accent hover:underline"
            >
              <LogIn className="w-3.5 h-3.5" />
              Sign in
            </Link>
          </div>
        </form>
      </div>
    </AuthShell>
  );
};
