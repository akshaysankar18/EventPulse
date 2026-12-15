import axios from 'axios';

function resolveApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL?.trim();
  if (!raw) {
    return '/api';
  }
  const normalized = raw.replace(/\/+$/, '');
  if (/^https?:\/\//i.test(normalized) && !normalized.endsWith('/api')) {
    return `${normalized}/api`;
  }
  return normalized;
}

const API_BASE_URL = resolveApiBaseUrl();

export const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('eventpulse_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/login')) {
      localStorage.removeItem('eventpulse_token');
      localStorage.removeItem('eventpulse_user');
    }
    return Promise.reject(error);
  }
);
