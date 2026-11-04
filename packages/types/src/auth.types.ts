export type Role = 'CUSTOMER' | 'VENDOR' | 'ADMIN';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest extends LoginRequest {
  fullName: string;
  phone?: string;
  role?: Role;
}

// Mirrors backend AuthResponse record
export interface AuthResponse {
  token: string;
  email: string;
  role: Role;
  userId: string;
}

export interface SessionUser {
  userId: string;
  email: string;
  role: Role;
}
