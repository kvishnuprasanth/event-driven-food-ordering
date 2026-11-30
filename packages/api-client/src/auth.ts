import { getApiClient } from './axios';
import type { AuthResponse, LoginRequest, RegisterRequest } from '@food-ordering/types';

export const authApi = {
  login: (payload: LoginRequest) => getApiClient().post<AuthResponse>('/auth/login', payload),

  register: (payload: RegisterRequest) =>
    getApiClient().post<AuthResponse>('/auth/register', payload),
};
