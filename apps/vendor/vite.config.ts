import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

const backend = process.env.VITE_PROXY_TARGET ?? 'http://localhost:8080';
const proxied = ['/auth', '/api', '/stores', '/products'];

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { '@': path.resolve(__dirname, 'src') } },
  // sockjs-client expects Node's `global`
  define: { global: 'globalThis' },
  server: {
    proxy: {
      ...Object.fromEntries(proxied.map((p) => [p, { target: backend, changeOrigin: true }])),
      '/ws': { target: backend, changeOrigin: true, ws: true },
    },
  },
});
