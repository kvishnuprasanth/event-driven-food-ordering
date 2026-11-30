import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { AuthResponse, SessionUser } from '@food-ordering/types';

interface AuthState {
  accessToken: string | null;
  user: SessionUser | null;
  isAuthenticated: boolean;
  setSession: (res: AuthResponse) => void;
  logout: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      user: null,
      isAuthenticated: false,
      setSession: ({ token, userId, email, role }) =>
        set({ accessToken: token, user: { userId, email, role }, isAuthenticated: true }),
      logout: () => set({ accessToken: null, user: null, isAuthenticated: false }),
    }),
    { name: 'food-ordering-customer-auth' },
  ),
);
