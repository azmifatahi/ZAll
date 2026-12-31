import { useEffect, useState } from 'react';
import HomePage from './pages/HomePage';
import PublicProfilePage from './pages/PublicProfilePage';
import EditProfilePage from './pages/EditProfilePage';
import TransfersPage from './pages/TransfersPage';

/**
 * Tiny path router (no react-router dependency):
 *   /            -> landing
 *   /u/:username -> public profile (what NFC tags / QR codes open)
 *   /edit        -> data-entry form ("رابط تعبئة البيانات" on the web)
 * The app strips the Vite base (e.g. /ZAll/ on GitHub Pages project sites)
 * so the same build works on GitHub Pages and on a Cloudflare custom domain.
 */
function currentRoute(): { name: 'home' | 'profile' | 'edit' | 'transfers'; username?: string } {
  const base = import.meta.env.BASE_URL.replace(/\/$/, '');
  let path = window.location.pathname;
  if (base && path.startsWith(base)) path = path.slice(base.length) || '/';
  const m = path.match(/^\/u\/([A-Za-z0-9_]+)\/?$/);
  if (m) return { name: 'profile', username: m[1] };
  if (path === '/edit' || path === '/edit/') return { name: 'edit' };
  if (path === '/transfers' || path === '/transfers/') return { name: 'transfers' };
  return { name: 'home' };
}

export default function App() {
  const [route, setRoute] = useState(currentRoute);

  useEffect(() => {
    const onPop = () => setRoute(currentRoute());
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, []);

  useEffect(() => {
    document.title =
      route.name === 'profile'
        ? `@${route.username} — ZAll`
        : route.name === 'transfers'
          ? 'التحويلات — ZAll'
          : route.name === 'edit'
          ? 'تعديل البروفايل — ZAll'
          : 'ZAll — بروفايل رقمي بـ NFC';
  }, [route]);

  if (route.name === 'profile' && route.username) {
    return <PublicProfilePage username={route.username} />;
  }
  if (route.name === 'edit') return <EditProfilePage />;
  if (route.name === 'transfers') return <TransfersPage />;
  return <HomePage />;
}
