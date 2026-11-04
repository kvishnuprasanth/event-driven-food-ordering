import { configureApiClient } from '@smartfood/api-client';
import { useAuthStore } from '@/store/auth.store';

configureApiClient({
  baseUrl: import.meta.env.VITE_API_BASE_URL ?? '',
  getAccessToken: () => useAuthStore.getState().accessToken,
  onUnauthorized: () => useAuthStore.getState().logout(),
});
