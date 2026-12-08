import React from 'react';

interface LogoProps {
  className?: string;
}

export const WhatsAppLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <circle cx="16" cy="16" r="15" fill="#25D366" />
    <path
      fill="#FFFFFF"
      d="M23.1 19.3c-.3-.2-1.9-.9-2.2-1-.3-.1-.5-.2-.7.2s-.8 1-1 1.2c-.2.2-.4.2-.7.1-.3-.2-1.4-.5-2.6-1.6-1-.9-1.6-2-1.8-2.3-.2-.3 0-.5.1-.6.1-.1.3-.4.5-.5.2-.2.2-.3.3-.5.1-.2 0-.4 0-.5 0-.2-.7-1.7-1-2.3-.2-.6-.5-.5-.7-.5h-.6c-.2 0-.5.1-.8.4-.3.3-1.1 1-1.1 2.5s1.1 2.9 1.2 3.1c.2.2 2.1 3.3 5.2 4.6.7.3 1.3.5 1.7.6.7.2 1.4.2 1.9.1.6-.1 1.9-.8 2.1-1.5.3-.7.3-1.3.2-1.5-.1-.1-.3-.2-.6-.3z"
    />
  </svg>
);

export const TelegramLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <circle cx="16" cy="16" r="15" fill="#229ED9" />
    <path
      fill="#FFFFFF"
      d="M22.9 9.7L7.8 15.5c-1 .4-1 1-.2 1.2l3.8 1.2 1.5 4.6c.2.5.1.7.6.7.4 0 .6-.2.9-.5l2.2-2.1 4.5 3.3c.8.5 1.4.2 1.6-.8l2.9-13.7c.3-1.2-.5-1.7-1.7-1.1zm-2.3 3.1l-6.8 6.1-.3 2.9-1.2-3.9 8.3-5.1z"
    />
  </svg>
);

export const GmailLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <rect x="2" y="5" width="28" height="22" rx="4" fill="#FFFFFF" stroke="#E5E7EB" />
    <path fill="#EA4335" d="M6 10.5V24h3.5V15.2L16 20l6.5-4.8V24H26V10.5L16 18 6 10.5z" />
    <path fill="#C5221F" d="M6 9.5a2 2 0 0 1 3.2-1.6L16 13l6.8-5.1A2 2 0 0 1 26 9.5v1.3L16 18.2 6 10.8V9.5z" />
  </svg>
);

export const InstagramLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <defs>
      <linearGradient id="igGrad" x1="0%" y1="100%" x2="100%" y2="0%">
        <stop offset="0%" stopColor="#F58529" />
        <stop offset="50%" stopColor="#DD2A7B" />
        <stop offset="100%" stopColor="#8134AF" />
      </linearGradient>
    </defs>
    <rect x="2" y="2" width="28" height="28" rx="8" fill="url(#igGrad)" />
    <rect x="7" y="7" width="18" height="18" rx="5" fill="none" stroke="#FFFFFF" strokeWidth="2.2" />
    <circle cx="16" cy="16" r="4.2" fill="none" stroke="#FFFFFF" strokeWidth="2.2" />
    <circle cx="21.5" cy="10.5" r="1.3" fill="#FFFFFF" />
  </svg>
);

export const LinkedInLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <rect x="2" y="2" width="28" height="28" rx="6" fill="#0A66C2" />
    <circle cx="9.6" cy="10.2" r="1.9" fill="#FFFFFF" />
    <rect x="7.9" y="13.5" width="3.4" height="10.8" rx="0.6" fill="#FFFFFF" />
    <path
      fill="#FFFFFF"
      d="M14 13.5h3.2v1.5c.6-.9 1.7-1.7 3.3-1.7 3 0 4.2 1.9 4.2 4.8v6.2h-3.4v-5.5c0-1.6-.5-2.6-1.9-2.6-1.3 0-2.1.9-2.1 2.5v5.6H14V13.5z"
    />
  </svg>
);

export const GitHubLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <circle cx="16" cy="16" r="14" fill="#181717" />
    <path
      fill="#FFFFFF"
      fillRule="evenodd"
      clipRule="evenodd"
      d="M16 7.5a8.5 8.5 0 0 0-2.7 16.6c.4.1.6-.2.6-.4v-1.5c-2.4.5-2.9-1-2.9-1-.4-1-.9-1.2-.9-1.2-.8-.5.1-.5.1-.5.9.1 1.3.9 1.3.9.8 1.3 2 .9 2.5.7.1-.6.3-.9.5-1.1-1.9-.2-3.9-.9-3.9-4.2 0-.9.3-1.7.9-2.3-.1-.2-.4-1.1.1-2.3 0 0 .7-.2 2.3.9a8 8 0 0 1 4.2 0c1.6-1.1 2.3-.9 2.3-.9.5 1.2.2 2.1.1 2.3.6.6.9 1.4.9 2.3 0 3.3-2 4-3.9 4.2.3.3.6.8.6 1.6v2.3c0 .2.2.5.6.4A8.5 8.5 0 0 0 16 7.5z"
    />
  </svg>
);

export const XLogo: React.FC<LogoProps> = ({ className = 'w-6 h-6' }) => (
  <svg viewBox="0 0 32 32" className={className} aria-hidden="true">
    <rect x="2" y="2" width="28" height="28" rx="7" fill="#111111" />
    <path
      fill="#FFFFFF"
      d="M21.4 8h2.8l-6.1 7 7.2 9h-5.6l-4.4-5.7-5 5.7H7.5l6.5-7.4L7.1 8h5.7l4 5.2L21.4 8zm-1 14.3h1.5L12 9.6h-1.6l10 12.7z"
    />
  </svg>
);

export const PlatformLogo: React.FC<{ platform: string; className?: string }> = ({
  platform,
  className = 'w-5 h-5',
}) => {
  switch ((platform || '').toLowerCase()) {
    case 'whatsapp':
      return <WhatsAppLogo className={className} />;
    case 'telegram':
      return <TelegramLogo className={className} />;
    case 'gmail':
      return <GmailLogo className={className} />;
    case 'instagram':
      return <InstagramLogo className={className} />;
    case 'linkedin':
      return <LinkedInLogo className={className} />;
    case 'github':
      return <GitHubLogo className={className} />;
    case 'x':
      return <XLogo className={className} />;
    default:
      return <TelegramLogo className={className} />;
  }
};
