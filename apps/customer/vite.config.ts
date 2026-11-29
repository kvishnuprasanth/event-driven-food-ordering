import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

const backend = process.env.VITE_PROXY_TARGET ?? 'http://localhost:8080';
const payments = process.env.VITE_PAYMENT_PROXY_TARGET ?? 'http://localhost:8081';
const proxied = ['/auth', '/api', '/stores', '/products'];

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { '@': path.resolve(__dirname, 'src') } },
  // sockjs-client expects Node's `global`
  define: { global: 'globalThis' },
  server: {
    proxy: {
      // Must come before '/api' so payment calls reach payment-service
      '/api/payments': { target: payments, changeOrigin: true },
      ...Object.fromEntries(proxied.map((p) => [p, { target: backend, changeOrigin: true }])),
      '/ws': { target: backend, changeOrigin: true, ws: true },
    },
  },
});
