import { useState, type CSSProperties } from 'react';
import type { Provider } from './providers';

/**
 * Provider logo tile: loads the institution's real logo/favicon from its
 * official domain (DuckDuckGo favicon service) and falls back to the
 * colored initials monogram when no logo is available.
 */
export default function ProviderTile({
  provider,
  initials,
  color,
  name,
  domain: domainProp,
  size = 44,
}: {
  provider?: Provider;
  initials?: string;
  color?: string;
  name?: string;
  domain?: string;
  size?: number;
}) {
  const [err, setErr] = useState(false);
  const domain = domainProp ?? provider?.domain;
  const init = initials ?? provider?.initials ?? (name ?? '').slice(0, 2).toUpperCase();
  const tone = color ?? provider?.color ?? '#6d28d9';

  if (domain && !err) {
    return (
      <img
        className="logo-tile"
        style={{ width: size, height: size }}
        src={`https://icons.duckduckgo.com/ip3/${domain}.ico`}
        alt={name ?? provider?.nameAr ?? ''}
        loading="lazy"
        onError={() => setErr(true)}
      />
    );
  }
  return (
    <span
      className="mono-tile"
      style={
        {
          width: size,
          height: size,
          fontSize: size >= 48 ? '1.02rem' : '0.85rem',
          '--tone': tone,
        } as CSSProperties
      }
    >
      {init}
    </span>
  );
}
