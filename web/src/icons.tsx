// Inline SVG icon set (no dependency). Stroke icons use currentColor;
// brand icons (WhatsApp, Instagram, ...) carry their fixed brand colors.
import type { ReactNode } from 'react';

export interface IconProps {
  size?: number;
  className?: string;
}

function Stroke({
  size = 22,
  className,
  children,
  filled = false,
}: IconProps & { children: ReactNode; filled?: boolean }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill={filled ? 'currentColor' : 'none'}
      stroke="currentColor"
      strokeWidth={filled ? 0 : 2}
      strokeLinecap="round"
      strokeLinejoin="round"
      className={className}
      aria-hidden="true"
      focusable="false"
    >
      {children}
    </svg>
  );
}

export const WhatsAppIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <circle cx="12" cy="12" r="10" fill="#25D366" />
    <g transform="translate(5.4 3.3) scale(0.55)">
      <path
        fill="#FFFFFF"
        d="M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"
      />
    </g>
  </svg>
);

export const InstagramIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <rect x="2.5" y="2.5" width="19" height="19" rx="5.5" fill="none" stroke="#E1306C" strokeWidth="2" />
    <circle cx="12" cy="12" r="4" fill="none" stroke="#E1306C" strokeWidth="2" />
    <circle cx="17.3" cy="6.7" r="1.3" fill="#E1306C" />
  </svg>
);

export const XIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <path
      fill="#64748B"
      d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"
    />
  </svg>
);

export const LinkedInIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <rect x="1.5" y="1.5" width="21" height="21" rx="5" fill="#0A66C2" />
    <circle cx="8.2" cy="7.4" r="1.5" fill="#FFFFFF" />
    <rect x="6.8" y="9.9" width="2.8" height="7.1" fill="#FFFFFF" />
    <path
      fill="#FFFFFF"
      d="M11.6 17v-7.1h2.7v1.2c.4-.8 1.4-1.5 2.7-1.5 1.9 0 3 1.3 3 3.6V17h-2.9v-3.2c0-1-.4-1.7-1.3-1.7-1 0-1.5.7-1.5 1.7V17z"
    />
  </svg>
);

export const FacebookIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <circle cx="12" cy="12" r="10.5" fill="#1877F2" />
    <path
      fill="#FFFFFF"
      d="M13.4 21v-6.9h2.3l.4-2.9h-2.7V9.3c0-.8.3-1.4 1.5-1.4h1.3V5.2c-.3 0-1.3-.1-2.5-.1-2.6 0-3.9 1.6-3.9 4.4v1.7H7.6v2.9h2.2V21z"
    />
  </svg>
);

export const TelegramIcon = ({ size = 22, className }: IconProps) => (
  <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true" focusable="false">
    <circle cx="12" cy="12" r="10.5" fill="#229ED9" />
    <path
      fill="#FFFFFF"
      d="M20.9 3.6 3.55 10.3c-.83.32-.8 1.5.06 1.8l4.4 1.38 1.68 5.27c.23.73 1.16.92 1.72.35l2.1-2.14 4.16 3.06c.76.56 1.84.09 2-.84l1.62-13.7c.11-.92-.79-1.62-1.65-1.28z"
      transform="translate(0.4 0.6) scale(0.92)"
    />
  </svg>
);

export const PhoneIcon = (p: IconProps) => (
  <Stroke {...p} filled>
    <path d="M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z" />
  </Stroke>
);

export const MailIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="3" y="5" width="18" height="14" rx="2.5" />
    <path d="M3.5 7l8.5 6 8.5-6" />
  </Stroke>
);

export const MapPinIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M12 21.5s-7-5.3-7-11a7 7 0 1 1 14 0c0 5.7-7 11-7 11z" />
    <circle cx="12" cy="10.3" r="2.7" />
  </Stroke>
);

export const GlobeIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="12" cy="12" r="9" />
    <path d="M3 12h18M12 3c2.6 2.7 4 5.8 4 9s-1.4 6.3-4 9c-2.6-2.7-4-5.8-4-9s1.4-6.3 4-9z" />
  </Stroke>
);

export const LinkIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M10 13.2a5 5 0 0 0 7.4.5l2.9-2.9a5 5 0 0 0-7-7l-1.7 1.7" />
    <path d="M14 10.8a5 5 0 0 0-7.4-.5l-2.9 2.9a5 5 0 0 0 7 7l1.7-1.7" />
  </Stroke>
);

export const AtSignIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="12" cy="12" r="4" />
    <path d="M16 12v4.3a2.7 2.7 0 0 0 5.4 0V12a8.5 8.5 0 1 0-8.5 8.5" />
  </Stroke>
);

export const BankIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M12 2.8 3 8h18L12 2.8z" />
    <path d="M5.5 8v8.5M9.8 8v8.5M14.2 8v8.5M18.5 8v8.5M3 16.5h18M3 20.5h18" />
  </Stroke>
);

export const CardIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="2.5" y="5.5" width="19" height="13" rx="2.5" />
    <path d="M2.5 10h19" />
  </Stroke>
);

export const UserIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="12" cy="8" r="4" />
    <path d="M4.5 20.5c.7-3.8 3.8-6 7.5-6s6.8 2.2 7.5 6" />
  </Stroke>
);

export const CopyIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="9" y="9" width="12" height="12" rx="2.5" />
    <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1" transform="translate(1 1)" />
  </Stroke>
);

export const CheckIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M4 12.5l5 5L20 6.5" strokeWidth={2.6} />
  </Stroke>
);

export const DownloadIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M12 3.5v11M6.5 10 12 15.5 17.5 10M4 20h16" />
  </Stroke>
);

export const FileIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M6 2.5h8L19 7.5v14H6z" />
    <path d="M14 2.5v5h5" />
  </Stroke>
);

export const ImageIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="3" y="4.5" width="18" height="15" rx="2.5" />
    <circle cx="8.6" cy="10" r="1.7" />
    <path d="M3.5 16.5l4.8-3.8 3.7 2.8 3-2.2 5.5 4" />
  </Stroke>
);

export const LockIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="4.5" y="10.5" width="15" height="10" rx="2.5" />
    <path d="M8 10.5V7a4 4 0 0 1 8 0v3.5" />
    <circle cx="12" cy="15.5" r="1.4" fill="currentColor" stroke="none" />
  </Stroke>
);

export const EyeIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M2.5 12S6 5.8 12 5.8 21.5 12 21.5 12 18 18.2 12 18.2 2.5 12 2.5 12z" />
    <circle cx="12" cy="12" r="3" />
  </Stroke>
);

export const ShareIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="18" cy="5" r="3" />
    <circle cx="6" cy="12" r="3" />
    <circle cx="18" cy="19" r="3" />
    <path d="M8.6 10.6l6.8-4.2M8.6 13.4l6.8 4.2" />
  </Stroke>
);

export const QrIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="3.5" y="3.5" width="6.5" height="6.5" rx="1.5" />
    <rect x="14" y="3.5" width="6.5" height="6.5" rx="1.5" />
    <rect x="3.5" y="14" width="6.5" height="6.5" rx="1.5" />
    <path d="M14 14h3v3h-3zM18 18h2.5v2.5H18z" fill="currentColor" stroke="none" />
  </Stroke>
);

export const NfcIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="6" cy="12" r="1.7" fill="currentColor" stroke="none" />
    <path d="M9.6 9.1a4.2 4.2 0 0 1 0 5.8M12.7 6.6a7.6 7.6 0 0 1 0 10.8M15.8 4.1a11.2 11.2 0 0 1 0 15.8" />
  </Stroke>
);

export const EditIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M16.8 3.4a2 2 0 0 1 2.8 0l1 1a2 2 0 0 1 0 2.8L8.6 19.2l-4.4 1.2 1.2-4.4z" />
  </Stroke>
);

export const BriefcaseIcon = (p: IconProps) => (
  <Stroke {...p}>
    <rect x="2.5" y="7.5" width="19" height="12.5" rx="2.5" />
    <path d="M9 7.5V5.8A2.3 2.3 0 0 1 11.3 3.5h1.4A2.3 2.3 0 0 1 15 5.8v1.7M2.5 13h19" />
  </Stroke>
);

export const CodeIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M8 7.5 3.5 12 8 16.5M16 7.5l4.5 4.5L16 16.5" />
  </Stroke>
);

export const ReceiptIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M5 2.8h14v18.4l-2.35-1.7-2.35 1.7-2.3-1.7-2.35 1.7-2.3-1.7L5 21.2z" />
    <path d="M8.5 8h7M8.5 12h7M8.5 16h4" />
  </Stroke>
);

export const WalletIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M4 7.6A2.6 2.6 0 0 1 6.6 5H20v4.2" />
    <path d="M4 7.6V18a2 2 0 0 0 2 2h14a1 1 0 0 0 1-1v-7.6a1 1 0 0 0-1-1H6.6A2.6 2.6 0 0 1 4 7.6z" />
    <circle cx="16.8" cy="15" r="1.1" fill="currentColor" stroke="none" />
  </Stroke>
);

export const SparklesIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M12 3l1.9 4.8L18.7 9.7l-4.8 1.9L12 16.4l-1.9-4.8L5.3 9.7l4.8-1.9L12 3z" />
    <path d="M19 15l.8 2 2 .8-2 .8L19 20.6l-.8-2-2-.8 2-.8L19 15zM5 16.5l.6 1.5 1.5.6-1.5.6L5 20.7l-.6-1.5-1.5-.6 1.5-.6L5 16.5z" />
  </Stroke>
);

export const SearchIcon = (p: IconProps) => (
  <Stroke {...p}>
    <circle cx="10.5" cy="10.5" r="6.5" />
    <path d="M15.3 15.3 21 21" />
  </Stroke>
);

export const TrashIcon = (p: IconProps) => (
  <Stroke {...p}>
    <path d="M4 7h16M9.5 7V4.8A.8.8 0 0 1 10.3 4h3.4a.8.8 0 0 1 .8.8V7M6.5 7l.9 12.2A2 2 0 0 0 9.4 21h5.2a2 2 0 0 0 2-1.8L17.5 7" />
    <path d="M10 11v5M14 11v5" />
  </Stroke>
);
