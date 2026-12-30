// GitHub Pages serves 404.html for unknown paths. Copying the SPA entry
// there makes deep links like /ZAll/u/azmi work without server rewrites.
// (Cloudflare Pages uses public/_redirects instead; this file is harmless.)
import { copyFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const dist = join(dirname(fileURLToPath(import.meta.url)), '..', 'dist');
copyFileSync(join(dist, 'index.html'), join(dist, '404.html'));
console.log('wrote dist/404.html (GitHub Pages SPA fallback)');
