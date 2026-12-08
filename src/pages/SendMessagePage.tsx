import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  CheckCheck,
  Search,
  Send,
  UserCheck,
  AlertCircle,
  MessageSquare,
} from 'lucide-react';
import { useAuth } from '../state/AuthProvider';
import { api } from '../services/api';
import { PlatformLogo } from '../components/icons/PlatformLogos';
import { WorkspaceUserView } from '../types/notification';
import { AVAILABILITY_OPTIONS } from '../utils/platformMeta';

interface AppTile {
  id: string;
  name: string;
  tagline: string;
  headerBg: string;
  bubbleBg: string;
  ringHover: string;
}

const SENDER_APPS: AppTile[] = [
  {
    id: 'whatsapp',
    name: 'WhatsApp',
    tagline: 'End-to-end messaging',
    headerBg: 'bg-[#075E54]',
    bubbleBg: 'bg-[#DCF8C6] text-[#111B21] dark:bg-[#005C4B] dark:text-[#E9EDEF]',
    ringHover: 'hover:border-emerald-500/60 hover:shadow-emerald-500/10',
  },
  {
    id: 'telegram',
    name: 'Telegram',
    tagline: 'Cloud messenger',
    headerBg: 'bg-[#229ED9]',
    bubbleBg: 'bg-[#EFFDDE] text-[#111B21] dark:bg-[#2B5278] dark:text-white',
    ringHover: 'hover:border-sky-500/60 hover:shadow-sky-500/10',
  },
  {
    id: 'gmail',
    name: 'Gmail',
    tagline: 'Email workspace',
    headerBg: 'bg-[#C5221F]',
    bubbleBg: 'bg-rose-500/10 text-sand-text border border-rose-500/25',
    ringHover: 'hover:border-rose-500/60 hover:shadow-rose-500/10',
  },
  {
    id: 'instagram',
    name: 'Instagram',
    tagline: 'Direct messages',
    headerBg: 'bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF]',
    bubbleBg: 'bg-gradient-to-r from-[#DD2A7B] to-[#8134AF] text-white',
    ringHover: 'hover:border-fuchsia-500/60 hover:shadow-fuchsia-500/10',
  },
  {
    id: 'linkedin',
    name: 'LinkedIn',
    tagline: 'Professional network',
    headerBg: 'bg-[#0A66C2]',
    bubbleBg: 'bg-[#0A66C2] text-white',
    ringHover: 'hover:border-blue-500/60 hover:shadow-blue-500/10',
  },
  {
    id: 'github',
    name: 'GitHub',
    tagline: 'Issues & PRs',
    headerBg: 'bg-[#24292F]',
    bubbleBg: 'bg-stone-800 text-white',
    ringHover: 'hover:border-stone-500/60',
  },
  {
    id: 'x',
    name: 'X',
    tagline: 'Direct messages',
    headerBg: 'bg-[#111111]',
    bubbleBg: 'bg-[#1D9BF0] text-white',
    ringHover: 'hover:border-slate-500/60',
  },
];

interface SentMessage {
  id: number;
  platform: string;
  recipientEmail: string;
  recipientName: string;
  message: string;
  sentAt: string;
}

export const SendMessagePage: React.FC = () => {
  const { user } = useAuth();

  const [appFilter, setAppFilter] = useState('');
  const [highlightedApp, setHighlightedApp] = useState<string | null>(null);
  const [activeApp, setActiveApp] = useState<AppTile | null>(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [searching, setSearching] = useState(false);
  const [matches, setMatches] = useState<WorkspaceUserView[]>([]);
  const [allContacts, setAllContacts] = useState<WorkspaceUserView[]>([]);
  const [selectedRecipient, setSelectedRecipient] = useState<WorkspaceUserView | null>(null);

  const [messageText, setMessageText] = useState('');
  const [sending, setSending] = useState(false);
  const [sentMessages, setSentMessages] = useState<SentMessage[]>([]);
  const [sendError, setSendError] = useState<string | null>(null);

  useEffect(() => {
    if (user?.email) {
      api
        .getContactsWithRoles(user.email)
        .then(setAllContacts)
        .catch(() => {});
    }
  }, [user?.email, activeApp]);

  const filteredApps = useMemo(() => {
    const q = appFilter.trim().toLowerCase();
    if (!q) return SENDER_APPS;
    return SENDER_APPS.filter(
      a => a.name.toLowerCase().includes(q) || a.tagline.toLowerCase().includes(q)
    );
  }, [appFilter]);

  useEffect(() => {
    if (!activeApp) return;
    const trimmed = searchQuery.trim();
    if (!trimmed) {
      setMatches([]);
      return;
    }
    const timer = setTimeout(() => {
      setSearching(true);
      api
        .searchWorkspaceUsers(trimmed)
        .then(res => setMatches(res))
        .catch(() => setMatches([]))
        .finally(() => setSearching(false));
    }, 150);
    return () => clearTimeout(timer);
  }, [activeApp, searchQuery]);

  const handleOpenApp = (app: AppTile) => {
    setActiveApp(app);
    setSearchQuery('');
    setMatches([]);
    setSendError(null);
  };

  const threadMessages = useMemo(() => {
    if (!activeApp || !selectedRecipient) return [];
    return sentMessages.filter(
      m => m.platform === activeApp.id && m.recipientEmail === selectedRecipient.email
    );
  }, [sentMessages, activeApp, selectedRecipient]);

  const sendCurrentMessage = async () => {
    if (!activeApp || !selectedRecipient || !messageText.trim() || sending) return;
    setSending(true);
    setSendError(null);
    const body = messageText.trim();
    try {
      const res = await api.submitNotification({
        platform: activeApp.id,
        sender: user?.name || 'User',
        message: body,
        recipientUser: selectedRecipient.name,
      });

      setSentMessages(prev => [
        ...prev,
        {
          id: res.id,
          platform: activeApp.id,
          recipientEmail: selectedRecipient.email,
          recipientName: selectedRecipient.name,
          message: body,
          sentAt: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        },
      ]);
      setMessageText('');
    } catch (err) {
      setSendError(err instanceof Error ? err.message : 'Could not send message');
    } finally {
      setSending(false);
    }
  };

  const handleSubmitForm = async (e: React.FormEvent) => {
    e.preventDefault();
    await sendCurrentMessage();
  };

  const contactListToShow = searchQuery.trim() ? matches : allContacts;

  if (!activeApp) {
    return (
      <div className="space-y-5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-sand-text">
              Choose an App to Send From
            </h2>
            <p className="text-xs text-sand-text-secondary mt-0.5">
              Double-click any app logo to search contacts in the system and send a live message.
            </p>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="w-3.5 h-3.5 text-sand-text-secondary absolute left-3 top-2.5" />
            <input
              type="text"
              value={appFilter}
              onChange={e => setAppFilter(e.target.value)}
              placeholder="Filter apps..."
              className="w-full pl-8 pr-3 py-2 rounded-lg bg-sand-surface border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
            />
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
          {filteredApps.map(app => {
            const isSelected = highlightedApp === app.id;
            const sentOnApp = sentMessages.filter(m => m.platform === app.id).length;
            return (
              <div
                key={app.id}
                onClick={() => setHighlightedApp(app.id)}
                onDoubleClick={() => handleOpenApp(app)}
                className={`group select-none cursor-pointer rounded-2xl border p-6 flex flex-col items-center text-center gap-3.5 transition-all duration-150 hover:-translate-y-1 shadow-subtle hover:shadow-lg ${
                  app.ringHover
                } ${
                  isSelected
                    ? 'bg-sand-surface border-sand-accent ring-2 ring-sand-accent/35'
                    : 'bg-sand-surface border-sand-border'
                }`}
              >
                <div className="relative">
                  <div className="w-16 h-16 rounded-2xl bg-sand-surface-secondary/80 border border-sand-border flex items-center justify-center shadow-sm group-hover:scale-105 transition-transform">
                    <PlatformLogo platform={app.id} className="w-10 h-10" />
                  </div>
                  <span className="absolute -bottom-1 -right-1 w-3.5 h-3.5 rounded-full bg-emerald-500 border-2 border-sand-surface" />
                </div>

                <div>
                  <h3 className="text-sm font-bold text-sand-text">{app.name}</h3>
                  <p className="text-[11px] text-sand-text-secondary mt-0.5">{app.tagline}</p>
                </div>

                <div className="flex items-center gap-2 pt-1">
                  <button
                    type="button"
                    onClick={e => {
                      e.stopPropagation();
                      handleOpenApp(app);
                    }}
                    className="px-3 py-1 rounded-full text-[11px] font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text group-hover:bg-sand-accent group-hover:text-white group-hover:border-sand-accent transition-colors"
                  >
                    Open
                  </button>
                  {sentOnApp > 0 && (
                    <span className="text-[10px] font-mono px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-700 dark:text-emerald-300">
                      {sentOnApp} sent
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div className="bg-sand-surface border border-sand-border rounded-2xl shadow-modal overflow-hidden flex flex-col min-h-[540px]">
      <div className={`${activeApp.headerBg} text-white px-4 sm:px-6 py-3.5 flex items-center justify-between`}>
        <div className="flex items-center gap-3">
          <button
            onClick={() => setActiveApp(null)}
            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-white/15 hover:bg-white/25 text-xs font-medium transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Apps</span>
          </button>
          <div className="w-8 h-8 rounded-lg bg-white flex items-center justify-center shadow-sm">
            <PlatformLogo platform={activeApp.id} className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-sm font-bold leading-none">{activeApp.name}</h2>
            <p className="text-[11px] text-white/80 mt-0.5">From: {user?.name}</p>
          </div>
        </div>
        <span className="text-[11px] px-2.5 py-0.5 rounded-full bg-white/20 font-medium">
          Connected
        </span>
      </div>

      <div className="flex-1 grid grid-cols-1 md:grid-cols-12 min-h-[470px]">
        <div className="md:col-span-5 lg:col-span-4 border-b md:border-b-0 md:border-r border-sand-border bg-sand-surface-secondary/25 flex flex-col">
          <div className="p-3.5 border-b border-sand-border">
            <div className="relative">
              <Search className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
              <input
                type="text"
                autoFocus
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                placeholder="Search contact name or email..."
                className="w-full pl-9 pr-3 py-2 rounded-xl bg-sand-surface border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-2 focus:ring-sand-accent"
              />
            </div>
          </div>

          <div className="flex-1 overflow-y-auto divide-y divide-sand-border/60">
            {searchQuery.trim() && searching ? (
              <div className="p-4 text-xs text-sand-text-secondary">Searching contacts...</div>
            ) : searchQuery.trim() && matches.length === 0 ? (
              <div className="p-4 text-xs text-sand-text-secondary flex items-start gap-2">
                <AlertCircle className="w-4 h-4 text-amber-500 flex-shrink-0 mt-0.5" />
                <span>
                  No user matched <strong>"{searchQuery}"</strong>. They appear once logged in.
                </span>
              </div>
            ) : contactListToShow.length === 0 ? (
              <div className="p-6 text-center text-xs text-sand-text-secondary">
                No contacts available yet. Log in with another account in a second tab to see them here.
              </div>
            ) : (
              contactListToShow.map(contact => {
                const avail = AVAILABILITY_OPTIONS.find(a => a.mode === contact.availabilityMode);
                const active = selectedRecipient?.email === contact.email;
                return (
                  <button
                    key={contact.email}
                    type="button"
                    onClick={() => setSelectedRecipient(contact)}
                    className={`w-full p-3.5 text-left flex items-center justify-between gap-2.5 transition-colors ${
                      active
                        ? 'bg-sand-accent/12 border-l-2 border-l-sand-accent'
                        : 'hover:bg-sand-surface-secondary/60'
                    }`}
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="relative flex-shrink-0">
                        <div className="w-10 h-10 rounded-full bg-sand-accent text-white flex items-center justify-center font-bold text-xs">
                          {contact.name.slice(0, 2).toUpperCase()}
                        </div>
                        <span
                          className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-sand-surface ${
                            avail?.dotClass || 'bg-emerald-500'
                          }`}
                        />
                      </div>
                      <div className="min-w-0">
                        <div className="text-xs font-bold text-sand-text flex items-center gap-1 truncate">
                          {contact.name}
                          <UserCheck className="w-3 h-3 text-emerald-600 flex-shrink-0" />
                        </div>
                        <div className="text-[11px] text-sand-text-secondary truncate">
                          {contact.email}
                        </div>
                      </div>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>

        <div className="md:col-span-7 lg:col-span-8 flex flex-col bg-sand-bg/40">
          {!selectedRecipient ? (
            <div className="flex-1 flex flex-col items-center justify-center p-8 text-center">
              <div className="w-14 h-14 rounded-2xl bg-sand-surface border border-sand-border flex items-center justify-center mb-3 shadow-subtle">
                <MessageSquare className="w-6 h-6 text-sand-accent" />
              </div>
              <h3 className="text-sm font-bold text-sand-text">
                Select a Contact to Message
              </h3>
              <p className="text-xs text-sand-text-secondary max-w-xs mt-1">
                Pick any user from the left list or search by name to send a live {activeApp.name} message.
              </p>
            </div>
          ) : (
            <>
              <div className="px-5 py-3 bg-sand-surface border-b border-sand-border flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-full bg-sand-accent text-white flex items-center justify-center font-bold text-xs">
                    {selectedRecipient.name.slice(0, 2).toUpperCase()}
                  </div>
                  <div>
                    <div className="text-xs font-bold text-sand-text">
                      {selectedRecipient.name}
                    </div>
                    <div className="text-[10px] text-sand-text-secondary">
                      {selectedRecipient.email}
                    </div>
                  </div>
                </div>
              </div>

              <div className="flex-1 p-5 overflow-y-auto space-y-3">
                {threadMessages.length === 0 ? (
                  <div className="h-full flex items-center justify-center text-xs text-sand-text-secondary">
                    Start a {activeApp.name} conversation with {selectedRecipient.name}.
                  </div>
                ) : (
                  threadMessages.map(m => (
                    <div key={m.id} className="flex justify-end">
                      <div
                        className={`max-w-[80%] rounded-2xl rounded-br-sm px-4 py-2.5 shadow-sm text-xs sm:text-sm ${activeApp.bubbleBg}`}
                      >
                        <p className="leading-relaxed whitespace-pre-wrap">{m.message}</p>
                        <div className="flex items-center justify-end gap-1 mt-1 text-[10px] opacity-75">
                          <span>{m.sentAt}</span>
                          <CheckCheck className="w-3.5 h-3.5" />
                        </div>
                      </div>
                    </div>
                  ))
                )}
              </div>

              <form
                onSubmit={handleSubmitForm}
                className="p-3.5 bg-sand-surface border-t border-sand-border space-y-2"
              >
                {sendError && (
                  <p className="text-xs text-rose-600 dark:text-rose-400">{sendError}</p>
                )}
                <div className="flex items-end gap-2">
                  <textarea
                    rows={2}
                    value={messageText}
                    onChange={e => setMessageText(e.target.value)}
                    onKeyDown={e => {
                      if (e.key === 'Enter' && !e.shiftKey) {
                        e.preventDefault();
                        sendCurrentMessage();
                      }
                    }}
                    placeholder={`Message ${selectedRecipient.name} on ${activeApp.name}... (Press Enter to send)`}
                    className="flex-1 px-3.5 py-2 rounded-xl bg-sand-surface-secondary border border-sand-border text-xs sm:text-sm text-sand-text resize-none focus:outline-none focus:ring-2 focus:ring-sand-accent"
                  />
                  <button
                    type="submit"
                    disabled={sending || !messageText.trim()}
                    className={`h-10 px-4 rounded-xl text-xs font-semibold text-white inline-flex items-center gap-1.5 ${activeApp.headerBg} hover:opacity-95 disabled:opacity-50 shadow-sm flex-shrink-0`}
                  >
                    <Send className="w-3.5 h-3.5" />
                    <span>Send</span>
                  </button>
                </div>
              </form>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
