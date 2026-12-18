export const API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');

export const STORAGE_KEYS = {
  TOKEN: 'kn_access_token',
  USER: 'kn_user',
};

export const UNAUTHORIZED_EVENT = 'kn:unauthorized';
