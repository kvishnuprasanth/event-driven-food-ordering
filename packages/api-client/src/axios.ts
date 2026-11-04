import axios from 'axios';
import type { AxiosInstance } from 'axios';

interface ApiClientConfig {
  baseUrl: string;
  getAccessToken: () => string | null;
  onUnauthorized?: () => void;
}

let config: ApiClientConfig = { baseUrl: '', getAccessToken: () => null };
let instance: AxiosInstance | null = null;

export function configureApiClient(next: ApiClientConfig) {
  config = next;
  instance = null; // rebuild with new config on next call
}

export function getApiClient(): AxiosInstance {
  if (instance) return instance;

  instance = axios.create({ baseURL: config.baseUrl, timeout: 15_000 });

  instance.interceptors.request.use((req) => {
    const token = config.getAccessToken();
    if (token) req.headers.Authorization = `Bearer ${token}`;
    return req;
  });

  instance.interceptors.response.use(
    (res) => res,
    (error: unknown) => {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        config.onUnauthorized?.();
      }
      return Promise.reject(error);
    },
  );

  return instance;
}

export function getAccessToken() {
  return config.getAccessToken();
}

export function getBaseUrl() {
  return config.baseUrl;
}
