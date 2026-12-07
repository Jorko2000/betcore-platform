import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// Read the project-root .env for local port overrides. CI can override VITE_BASE_PATH.
const runtimeEnv = (globalThis as unknown as { process?: { env?: Record<string, string | undefined> } }).process?.env ?? {};

export default defineConfig(({ mode }) => {
  const rootEnv = loadEnv(mode, '..', '');
  const env = { ...rootEnv, ...runtimeEnv };
  return {
    base: env.VITE_BASE_PATH || '/',
    plugins: [react()],
    server: {
      host: '0.0.0.0',
      port: 5274,
      strictPort: true,
      proxy: {
        '/api/sportsbook': { target: `http://localhost:${env.BETCORE_SPORTSBOOK_PORT || '8281'}`, changeOrigin: true, rewrite: (path) => path.replace(/^\/api\/sportsbook/, '') },
        '/api/wallet': { target: `http://localhost:${env.BETCORE_WALLET_PORT || '8282'}`, changeOrigin: true, rewrite: (path) => path.replace(/^\/api\/wallet/, '') },
        '/api/betting': { target: `http://localhost:${env.BETCORE_BETTING_PORT || '8283'}`, changeOrigin: true, rewrite: (path) => path.replace(/^\/api\/betting/, '') }
      }
    }
  };
});
