import apiClient from './apiClient';

export const advisoryService = {
  // Crop Recommendations
  async recommendCrop(payload) {
    const { data } = await apiClient.post('/api/recommendations/crop', payload);
    return data;
  },
  async getRecommendations(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/recommendations', { params: { page, size } });
    return data;
  },
  async getRecommendationById(id) {
    const { data } = await apiClient.get(`/api/recommendations/${id}`);
    return data;
  },

  // Yield Prediction
  async predictYield(payload) {
    const { data } = await apiClient.post('/api/yield/predict', payload);
    return data;
  },
  async getYieldHistory(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/yield/history', { params: { page, size } });
    return data;
  },
  async getYieldById(id) {
    const { data } = await apiClient.get(`/api/yield/${id}`);
    return data;
  },

  // Disease Detection (Multipart)
  async predictRiceDisease(file) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post('/api/disease/rice/predict', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 25000,
    });
    return data;
  },
  async detectDisease({ imageFile, farmId, cropName }) {
    const formData = new FormData();
    formData.append('image', imageFile);
    if (farmId) formData.append('farmId', String(farmId));
    if (cropName) formData.append('cropName', cropName);
    const { data } = await apiClient.post('/api/disease/detect', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
  async getDiseaseHistory(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/disease/history', { params: { page, size } });
    return data;
  },
  async getDiseaseById(id) {
    const { data } = await apiClient.get(`/api/disease/${id}`);
    return data;
  },

  // Fertilizer Advisor
  async recommendFertilizer(payload) {
    const { data } = await apiClient.post('/api/fertilizer/recommend', payload);
    return data;
  },
  async getFertilizerHistory(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/fertilizer/history', { params: { page, size } });
    return data;
  },
  async getFertilizerById(id) {
    const { data } = await apiClient.get(`/api/fertilizer/${id}`);
    return data;
  },

  // Irrigation Advisor
  async recommendIrrigation(payload) {
    const { data } = await apiClient.post('/api/irrigation/recommend', payload);
    return data;
  },
  async getIrrigationHistory(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/irrigation/history', { params: { page, size } });
    return data;
  },
};
