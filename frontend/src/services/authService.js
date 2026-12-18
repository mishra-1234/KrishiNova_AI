import apiClient from './apiClient';

export const authService = {
  async register(payload, photoFile = null) {
    if (photoFile) {
      const formData = new FormData();
      Object.entries(payload || {}).forEach(([key, value]) => {
        if (value !== undefined && value !== null) {
          formData.append(key, String(value));
        }
      });
      formData.append('photo', photoFile);
      const { data } = await apiClient.post('/api/auth/register', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      return data;
    }

    const { data } = await apiClient.post('/api/auth/register', payload);
    return data;
  },

  async login(credentials) {
    const { data } = await apiClient.post('/api/auth/login', credentials);
    return data;
  },

  async getAuthProfile() {
    const { data } = await apiClient.get('/api/auth/profile');
    return data;
  },

  async sendForgotPasswordOtp(email) {
    const { data } = await apiClient.post('/api/auth/forgot-password/send-otp', { email });
    return data;
  },

  async verifyForgotPasswordOtp({ email, otp }) {
    const { data } = await apiClient.post('/api/auth/forgot-password/verify-otp', { email, otp });
    return data;
  },

  async resetForgotPassword({ email, resetToken, newPassword }) {
    const { data } = await apiClient.post('/api/auth/forgot-password/reset-password', {
      email,
      resetToken,
      newPassword,
    });
    return data;
  },
};
