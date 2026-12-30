import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// NOTE: GitHub Pages SPA fallback (dist/404.html) is produced by
// scripts/make-404.mjs, run at the end of `npm run build`.
// Cloudflare Pages uses public/_redirects instead.

export default defineConfig({
  plugins: [react()],
  // Root by default (Cloudflare custom domain). For GitHub Pages project sites
  // set VITE_BASE=/<repo>/ in the workflow (already done in web-pages.yml).
  base: process.env.VITE_BASE || '/',
});
