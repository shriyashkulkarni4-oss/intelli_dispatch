import React, { useEffect, useState } from 'react';
import { Crown, RefreshCw, UserCog, CheckCircle2 } from 'lucide-react';
import { api } from '../services/api';
import { useAuth } from '../state/AuthProvider';
import { useNotifications } from '../state/NotificationProvider';
import { WorkspaceUserView } from '../types/notification';

const ASSIGNABLE_ROLES = [
  { id: 'Auto', label: 'Auto (Default)', hint: 'Inferred automatically' },
  { id: 'VIP', label: 'VIP', hint: 'Importance 5/5 + VIP Breakthrough' },
  { id: 'Professor', label: 'Professor', hint: 'Importance 5/5 + Key Sender' },
  { id: 'Family', label: 'Family Member', hint: 'Importance 4/5 + Key Sender' },
  { id: 'Manager', label: 'Manager', hint: 'Importance 4/5 + Key Sender' },
  { id: 'Client', label: 'Client', hint: 'Importance 4/5 + Key Sender' },
  { id: 'Recruiter', label: 'Recruiter', hint: 'Importance 4/5 + Key Sender' },
  { id: 'Friend', label: 'Friend', hint: 'Importance 2/5 (Casual)' },
];

export const AssignRolePage: React.FC = () => {
  const { user } = useAuth();
  const { refreshAll } = useNotifications();
  const [contacts, setContacts] = useState<WorkspaceUserView[]>([]);
  const [loading, setLoading] = useState(true);
  const [savedNotice, setSavedNotice] = useState<string | null>(null);

  const loadContacts = async () => {
    if (!user?.email) return;
    setLoading(true);
    try {
      const list = await api.getContactsWithRoles(user.email);
      setContacts(list);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadContacts();
  }, [user?.email]);

  const handleAssignRole = async (contact: WorkspaceUserView, role: string) => {
    if (!user?.email) return;
    await api.assignContactRole({
      ownerEmail: user.email,
      contactEmail: contact.email,
      contactName: contact.name,
      role,
    });
    setContacts(prev =>
      prev.map(c => (c.email === contact.email ? { ...c, assignedRole: role } : c))
    );
    setSavedNotice(`Assigned "${role}" to ${contact.name}. Priority Inbox updated!`);
    await refreshAll();
    setTimeout(() => setSavedNotice(null), 3000);
  };

  return (
    <div className="space-y-5">
      <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-bold text-sand-text flex items-center gap-2">
            <UserCog className="w-4 h-4 text-sand-accent" />
            Assign Roles to Workspace Contacts
          </h2>
          <p className="text-xs text-sand-text-secondary mt-0.5">
            Every user logged into IntelliDispatch appears below. Assign who they are to you (Family, Professor, Friend, VIP, Manager), and their messages automatically re-rank in your Priority Inbox.
          </p>
        </div>

        <button
          onClick={loadContacts}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text hover:bg-sand-muted/50 self-start"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          Refresh Contacts
        </button>
      </div>

      {savedNotice && (
        <div className="p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/30 text-xs text-emerald-800 dark:text-emerald-300 flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
          <span>{savedNotice}</span>
        </div>
      )}

      {loading ? (
        <div className="p-10 text-center text-xs text-sand-text-secondary bg-sand-surface border border-sand-border rounded-xl">
          Loading contacts...
        </div>
      ) : contacts.length === 0 ? (
        <div className="p-10 text-center text-xs text-sand-text-secondary bg-sand-surface border border-sand-border rounded-xl">
          No contacts found in the system yet.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {contacts.map(contact => {
            const currentRole = contact.assignedRole || 'Auto';
            const isSelf = contact.email.toLowerCase() === (user?.email || '').toLowerCase();
            return (
              <div
                key={contact.email}
                className="bg-sand-surface border border-sand-border rounded-xl p-4 shadow-subtle flex flex-col justify-between gap-4"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-11 h-11 rounded-full bg-sand-accent text-white flex items-center justify-center font-bold text-sm flex-shrink-0">
                      {contact.name.slice(0, 2).toUpperCase()}
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <h3 className="text-sm font-bold text-sand-text truncate">
                          {contact.name}
                        </h3>
                        {currentRole === 'VIP' && (
                          <Crown className="w-3.5 h-3.5 text-amber-500 flex-shrink-0" />
                        )}
                        {isSelf && (
                          <span className="text-[10px] px-1.5 py-0.5 rounded bg-sand-surface-secondary border border-sand-border text-sand-text-secondary">
                            You
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-sand-text-secondary truncate">{contact.email}</p>
                    </div>
                  </div>

                  <span className="text-[11px] font-semibold px-2.5 py-0.5 rounded-full bg-sand-surface-secondary border border-sand-border text-sand-text">
                    {currentRole}
                  </span>
                </div>

                <div className="space-y-1.5">
                  <label className="block text-[11px] font-semibold text-sand-text-secondary">
                    Assigned Role for {contact.name}
                  </label>
                  <div className="flex flex-wrap gap-1.5">
                    {ASSIGNABLE_ROLES.map(roleOpt => {
                      const active = currentRole.toLowerCase() === roleOpt.id.toLowerCase();
                      return (
                        <button
                          key={roleOpt.id}
                          type="button"
                          onClick={() => handleAssignRole(contact, roleOpt.id)}
                          title={roleOpt.hint}
                          className={`px-2.5 py-1 rounded-lg text-[11px] font-medium border transition-all ${
                            active
                              ? 'bg-sand-accent text-white border-sand-accent shadow-sm'
                              : 'bg-sand-surface-secondary/60 text-sand-text-secondary border-sand-border hover:text-sand-text'
                          }`}
                        >
                          {roleOpt.label}
                        </button>
                      );
                    })}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
