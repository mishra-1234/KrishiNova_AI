import apiClient from './apiClient';

export const weatherService = {
  async getWeatherByCoordinates(latitude, longitude) {
    const { data } = await apiClient.get('/api/weather', {
      params: { latitude, longitude },
      timeout: 15000,
    });
    return data;
  },

  async searchLocations(query) {
    const { data } = await apiClient.get('/api/weather/locations', {
      params: { query },
      timeout: 12000,
    });
    return data;
  },
};
