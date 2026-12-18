import apiClient from './apiClient';

export const farmerService = {
  async getProfile() {
    const { data } = await apiClient.get('/api/farmer/profile');
    return data;
  },

  async updateProfile(payload) {
    const { data } = await apiClient.put('/api/farmer/profile', payload);
    return data;
  },

  async uploadProfilePhoto(photoFile) {
    const formData = new FormData();
    formData.append('photo', photoFile);
    const { data } = await apiClient.post('/api/farmer/profile/photo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  async removeProfilePhoto() {
    const { data } = await apiClient.delete('/api/farmer/profile/photo');
    return data;
  },
};
