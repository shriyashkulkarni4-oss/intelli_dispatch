import React, { useEffect, useState } from 'react';
import {
  Save,
  Sun,
  Moon,
  Trash2,
  Crown,
  Plus,
  X,
  RotateCcw,
  Sliders,
  Sparkles,
  Database,
  CheckCircle2,
  AlertCircle,
} from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import { useTheme } from '../state/ThemeProvider';
import { api } from '../services/api';
import { PlatformLogo } from '../components/icons/PlatformLogos';
import { getPlatformMeta } from '../utils/platformMeta';

const DEFAULT_PLATFORM_WEIGHTS: Record<string, number> = {
  gmail: 8,
  linkedin: 6,
  github: 5,
  whatsapp: 2,
  telegram: 0,
  x: -3,
  instagram: -5,
};

const PLATFORM_ORDER = ['gmail', 'linkedin', 'github', 'whatsapp', 'telegram', 'x', 'instagram'];

export const SettingsPage: React.FC = () => {
  const { availability, updateAvailability, clearAllNotifications, integrations, refreshAll } =
    useNotifications();
  const { theme, toggleTheme } = useTheme();

  const [busyThreshold, setBusyThreshold] = useState(availability?.busyThreshold ?? 58);
  const [focusThreshold, setFocusThreshold] = useState(availability?.focusThreshold ?? 70);
  const [dndThreshold, setDndThreshold] = useState(availability?.dndThreshold ?? 88);
  const [statusNote, setStatusNote] = useState(availability?.statusNote ?? '');
  const [vipInput, setVipInput] = useState('');
  const [vips, setVips] = useState<string[]>(availability?.vipSenders ?? []);
  const [platformWeights, setPlatformWeights] = useState<Record<string, number>>({
    ...DEFAULT_PLATFORM_WEIGHTS,
    ...(availability?.platformWeights ?? {}),
  });

  const [aiProvider, setAiProvider] = useState(integrations?.aiProvider || 'gemini');
  const [aiModel, setAiModel] = useState(integrations?.aiModel || 'gemini-2.5-flash');
  const [aiApiKey, setAiApiKey] = useState('');
  const [firebaseDatabaseUrl, setFirebaseDatabaseUrl] = useState('');
  const [firebaseAuthToken, setFirebaseAuthToken] = useState('');

  const [savedMsg, setSavedMsg] = useState<string | null>(null);
  const [weightsSavedMsg, setWeightsSavedMsg] = useState<string | null>(null);
  const [integrationsMsg, setIntegrationsMsg] = useState<string | null>(null);
  const [savingIntegrations, setSavingIntegrations] = useState(false);

  useEffect(() => {
    if (!availability) return;
    setBusyThreshold(availability.busyThreshold);
    setFocusThreshold(availability.focusThreshold);
    setDndThreshold(availability.dndThreshold);
    setStatusNote(availability.statusNote || '');
    setVips(availability.vipSenders || []);
    setPlatformWeights({
      ...DEFAULT_PLATFORM_WEIGHTS,
      ...(availability.platformWeights || {}),
    });
  }, [availability]);

  useEffect(() => {
    if (!integrations) return;
    if (integrations.aiProvider) setAiProvider(integrations.aiProvider);
    if (integrations.aiModel) setAiModel(integrations.aiModel);
  }, [integrations]);

  const handleAddVip = () => {
    const trimmed = vipInput.trim();
    if (trimmed && !vips.includes(trimmed)) {
      setVips(prev => [...prev, trimmed]);
      setVipInput('');
    }
  };

  const handleSaveRules = async (e: React.FormEvent) => {
    e.preventDefault();
    await updateAvailability({
      busyThreshold,
      focusThreshold,
      dndThreshold,
      statusNote,
      vipSenders: vips,
    });
    setSavedMsg('Availability & VIP rules saved.');
    setTimeout(() => setSavedMsg(null), 3000);
  };

  const handleSaveWeights = async (e: React.FormEvent) => {
    e.preventDefault();
    await updateAvailability({ platformWeights });
    setWeightsSavedMsg('Platform weightages updated and synced to Inbox.');
    setTimeout(() => setWeightsSavedMsg(null), 3000);
  };

  const handleResetWeights = async () => {
    const reset = { ...DEFAULT_PLATFORM_WEIGHTS };
    setPlatformWeights(reset);
    await updateAvailability({ platformWeights: reset });
    setWeightsSavedMsg('Platform weightages reset to defaults.');
    setTimeout(() => setWeightsSavedMsg(null), 3000);
  };

  const handleSaveIntegrations = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingIntegrations(true);
    setIntegrationsMsg(null);
    try {
      await api.updateSystemIntegrations({
        aiProvider: aiProvider.trim(),
        aiModel: aiModel.trim(),
        aiApiKey: aiApiKey.trim() || undefined,
        firebaseDatabaseUrl: firebaseDatabaseUrl.trim() || undefined,
        firebaseAuthToken: firebaseAuthToken.trim() || undefined,
      });
      setAiApiKey('');
      setFirebaseDatabaseUrl('');
      setFirebaseAuthToken('');
      await refreshAll();
      setIntegrationsMsg('Integration settings applied for this server session.');
      setTimeout(() => setIntegrationsMsg(null), 3500);
    } catch (err) {
      setIntegrationsMsg(
        err instanceof Error ? err.message : 'Failed to update integration settings.'
      );
    } finally {
      setSavingIntegrations(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <form
        onSubmit={handleSaveRules}
        className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle space-y-5"
      >
        <h3 className="text-sm font-bold text-sand-text">
          Availability &amp; VIP Prioritization Rules
        </h3>

        <div>
          <label className="block text-xs font-semibold text-sand-text mb-1">
            Availability Note
          </label>
          <input
            type="text"
            value={statusNote}
            onChange={e => setStatusNote(e.target.value)}
            placeholder="e.g. In DAA Lab until 5 PM"
            className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text"
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
          <div>
            <label className="block font-semibold text-sand-text mb-1">
              Busy Mode Cutoff: {busyThreshold}/100
            </label>
            <input
              type="range"
              min={20}
              max={90}
              value={busyThreshold}
              onChange={e => setBusyThreshold(Number(e.target.value))}
              className="w-full accent-sand-accent"
            />
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">
              Focus Mode Cutoff: {focusThreshold}/100
            </label>
            <input
              type="range"
              min={30}
              max={95}
              value={focusThreshold}
              onChange={e => setFocusThreshold(Number(e.target.value))}
              className="w-full accent-sand-accent"
            />
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">
              DND Override Cutoff: {dndThreshold}/100
            </label>
            <input
              type="range"
              min={60}
              max={100}
              value={dndThreshold}
              onChange={e => setDndThreshold(Number(e.target.value))}
              className="w-full accent-sand-accent"
            />
          </div>
        </div>

        <div className="space-y-2">
          <label className="block text-xs font-semibold text-sand-text flex items-center gap-1.5">
            <Crown className="w-3.5 h-3.5 text-amber-500" />
            VIP Senders &amp; Role Keywords (Always Boosted)
          </label>

          <div className="flex flex-wrap gap-1.5">
            {vips.map(vip => (
              <span
                key={vip}
                className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs bg-sand-surface-secondary border border-sand-border text-sand-text"
              >
                {vip}
                <button
                  type="button"
                  onClick={() => setVips(prev => prev.filter(v => v !== vip))}
                  className="text-sand-text-secondary hover:text-rose-500"
                >
                  <X className="w-3 h-3" />
                </button>
              </span>
            ))}
          </div>

          <div className="flex gap-2">
            <input
              type="text"
              value={vipInput}
              onChange={e => setVipInput(e.target.value)}
              placeholder="Add VIP name or keyword (e.g. Mom, Mentor, HR)"
              className="flex-1 px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text"
            />
            <button
              type="button"
              onClick={handleAddVip}
              className="inline-flex items-center gap-1 px-3 py-2 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              <Plus className="w-3.5 h-3.5" /> Add
            </button>
          </div>
        </div>

        <div className="flex items-center justify-between pt-2">
          {savedMsg ? (
            <span className="text-xs text-emerald-700 dark:text-emerald-300 font-medium">
              {savedMsg}
            </span>
          ) : (
            <span />
          )}
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90"
          >
            <Save className="w-3.5 h-3.5" /> Save Rules
          </button>
        </div>
      </form>

      {/* Manual Platform Priority Weightages */}
      <form
        onSubmit={handleSaveWeights}
        className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle space-y-4"
      >
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-bold text-sand-text flex items-center gap-2">
              <Sliders className="w-4 h-4 text-sand-accent" />
              Platform Priority Weightages
            </h3>
            <p className="text-xs text-sand-text-secondary mt-0.5">
              Customize how each app shifts message priority (-15 to +20). Priority Inbox re-ranks live when saved.
            </p>
          </div>
          <button
            type="button"
            onClick={handleResetWeights}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text hover:bg-sand-muted/50 self-start"
          >
            <RotateCcw className="w-3.5 h-3.5" /> Reset Defaults
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {PLATFORM_ORDER.map(platform => {
            const meta = getPlatformMeta(platform);
            const weight = platformWeights[platform] ?? 0;
            return (
              <div
                key={platform}
                className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border space-y-2"
              >
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <PlatformLogo platform={platform} className="w-5 h-5" />
                    <span className="text-xs font-semibold text-sand-text">{meta.label}</span>
                  </div>
                  <span
                    className={`text-xs font-mono font-bold px-2 py-0.5 rounded border ${
                      weight > 0
                        ? 'bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 border-emerald-500/30'
                        : weight < 0
                          ? 'bg-rose-500/10 text-rose-700 dark:text-rose-300 border-rose-500/30'
                          : 'bg-sand-surface text-sand-text-secondary border-sand-border'
                    }`}
                  >
                    {weight >= 0 ? `+${weight}` : weight}
                  </span>
                </div>
                <input
                  type="range"
                  min={-15}
                  max={20}
                  step={1}
                  value={weight}
                  onChange={e =>
                    setPlatformWeights(prev => ({
                      ...prev,
                      [platform]: Number(e.target.value),
                    }))
                  }
                  aria-label={`${meta.label} weight`}
                  className="w-full accent-sand-accent"
                />
                <div className="flex justify-between text-[10px] text-sand-text-secondary">
                  <span>-15 (Deprioritize)</span>
                  <span>Default: {DEFAULT_PLATFORM_WEIGHTS[platform] >= 0 ? `+${DEFAULT_PLATFORM_WEIGHTS[platform]}` : DEFAULT_PLATFORM_WEIGHTS[platform]}</span>
                  <span>+20 (Boost)</span>
                </div>
              </div>
            );
          })}
        </div>

        <div className="flex items-center justify-between pt-1">
          {weightsSavedMsg ? (
            <span className="text-xs text-emerald-700 dark:text-emerald-300 font-medium">
              {weightsSavedMsg}
            </span>
          ) : (
            <span />
          )}
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90"
          >
            <Save className="w-3.5 h-3.5" /> Save Weights
          </button>
        </div>
      </form>

      {/* AI Rating & Firebase Persistence (.env / Runtime) */}
      <form
        onSubmit={handleSaveIntegrations}
        className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle space-y-4"
      >
        <div>
          <h3 className="text-sm font-bold text-sand-text flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-sand-accent" />
            AI Rating &amp; Firebase Database (.env / Runtime)
          </h3>
          <p className="text-xs text-sand-text-secondary mt-0.5">
            Messages are rated 1-5 urgency &amp; deadline by AI when <code className="px-1 py-0.5 rounded bg-sand-surface-secondary">AI_API_KEY</code> is configured, and synced to Firebase Realtime Database alongside disk H2 persistence.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border flex items-start gap-2.5">
            {integrations?.aiConfigured ? (
              <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 flex-shrink-0 mt-0.5" />
            ) : (
              <AlertCircle className="w-4 h-4 text-amber-600 dark:text-amber-400 flex-shrink-0 mt-0.5" />
            )}
            <div>
              <p className="font-semibold text-sand-text">
                AI Rating: {integrations?.aiConfigured ? 'Connected' : 'Heuristic Fallback'}
              </p>
              <p className="text-[11px] text-sand-text-secondary">
                {integrations?.aiProvider || 'gemini'} · {integrations?.aiModel || 'gemini-2.5-flash'}
              </p>
            </div>
          </div>

          <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border flex items-start gap-2.5">
            {integrations?.firebaseConfigured ? (
              <Database className="w-4 h-4 text-emerald-600 dark:text-emerald-400 flex-shrink-0 mt-0.5" />
            ) : (
              <Database className="w-4 h-4 text-amber-600 dark:text-amber-400 flex-shrink-0 mt-0.5" />
            )}
            <div>
              <p className="font-semibold text-sand-text">
                Firebase Sync: {integrations?.firebaseConfigured ? 'Connected' : 'Disk H2 Only'}
              </p>
              <p className="text-[11px] text-sand-text-secondary truncate max-w-[230px]">
                {integrations?.firebaseHost || 'Set FIREBASE_DATABASE_URL in .env'}
              </p>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
          <div>
            <label className="block font-semibold text-sand-text mb-1">AI Provider</label>
            <select
              value={aiProvider}
              onChange={e => setAiProvider(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              <option value="gemini">gemini</option>
              <option value="openai">openai</option>
              <option value="groq">groq</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold text-sand-text mb-1">AI Model</label>
            <input
              type="text"
              value={aiModel}
              onChange={e => setAiModel(e.target.value)}
              placeholder="gemini-2.5-flash"
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            />
          </div>
          <div>
            <label className="block font-semibold text-sand-text mb-1">
              AI API Key (optional override)
            </label>
            <input
              type="password"
              value={aiApiKey}
              onChange={e => setAiApiKey(e.target.value)}
              placeholder="Leave blank to keep .env key"
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div>
            <label className="block font-semibold text-sand-text mb-1">
              Firebase Database URL (optional override)
            </label>
            <input
              type="url"
              value={firebaseDatabaseUrl}
              onChange={e => setFirebaseDatabaseUrl(e.target.value)}
              placeholder="https://your-project-default-rtdb.firebaseio.com"
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            />
          </div>
          <div>
            <label className="block font-semibold text-sand-text mb-1">
              Firebase Auth Token (optional)
            </label>
            <input
              type="password"
              value={firebaseAuthToken}
              onChange={e => setFirebaseAuthToken(e.target.value)}
              placeholder="Optional database secret / token"
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            />
          </div>
        </div>

        <div className="flex items-center justify-between pt-1">
          {integrationsMsg ? (
            <span className="text-xs text-emerald-700 dark:text-emerald-300 font-medium">
              {integrationsMsg}
            </span>
          ) : (
            <span />
          )}
          <button
            type="submit"
            disabled={savingIntegrations}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90 disabled:opacity-60"
          >
            <Save className="w-3.5 h-3.5" />
            {savingIntegrations ? 'Applying...' : 'Apply Runtime Keys'}
          </button>
        </div>
      </form>

      {/* Appearance & Reset */}
      <div className="bg-sand-surface border border-sand-border rounded-xl p-6 shadow-subtle flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h3 className="text-sm font-bold text-sand-text">Appearance &amp; Workspace Reset</h3>
          <p className="text-xs text-sand-text-secondary mt-0.5">
            Switch between warm light &amp; dark espresso themes, or clear persisted notifications for a fresh demo.
          </p>
        </div>
        <div className="flex items-center gap-2.5">
          <button
            onClick={toggleTheme}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text"
          >
            {theme === 'light' ? <Moon className="w-3.5 h-3.5" /> : <Sun className="w-3.5 h-3.5" />}
            {theme === 'light' ? 'Dark Mode' : 'Light Mode'}
          </button>
          <button
            onClick={() => clearAllNotifications()}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-rose-600 text-white hover:bg-rose-700"
          >
            <Trash2 className="w-3.5 h-3.5" /> Clear Inbox
          </button>
        </div>
      </div>
    </div>
  );
};
