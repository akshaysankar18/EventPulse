import { api } from './api';
import { AuthResponse, User, UserRole } from '../types';

export const authService = {
  async register(payload: {
    fullName: string;
    email: string;
    password: string;
    organization?: string;
    phone?: string;
    bio?: string;
    role?: UserRole;
  }): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  async login(payload: { email: string; password: string }): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  async authenticateWithSupabase(payload: {
    accessToken: string;
    role?: UserRole;
    organization?: string;
  }): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/oauth/supabase', payload);
    return data;
  },

  async getMe(): Promise<User> {
    const { data } = await api.get<User>('/auth/me');
    return data;
  },

  async updateProfile(payload: {
    fullName: string;
    organization?: string;
    phone?: string;
    bio?: string;
  }): Promise<User> {
    const { data } = await api.put<User>('/auth/profile', payload);
    return data;
  },
};
