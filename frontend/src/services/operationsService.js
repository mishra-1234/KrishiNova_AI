import apiClient from './apiClient';

export const operationsService = {
  // Weather
  async getCurrentWeather(location) {
    const { data } = await apiClient.get('/api/weather/current', { params: { location } });
    return data;
  },
  async getWeatherForecast(location, days = 5) {
    const { data } = await apiClient.get('/api/weather/forecast', { params: { location, days } });
    return data;
  },
  async getWeatherAlerts(location) {
    const { data } = await apiClient.get('/api/weather/alerts', { params: { location } });
    return data;
  },

  // Mandi Prices
  async getMandiPrices(filters = {}) {
    const params = { page: filters.page ?? 0, size: filters.size ?? 20 };
    if (filters.crop) params.crop = filters.crop;
    if (filters.state) params.state = filters.state;
    if (filters.district) params.district = filters.district;
    if (filters.market) params.market = filters.market;
    if (filters.date) params.date = filters.date;
    const { data } = await apiClient.get('/api/mandi/prices', { params });
    return data;
  },
  async getMandiPricesByCrop(cropName, filters = {}) {
    const params = {};
    if (filters.state) params.state = filters.state;
    if (filters.district) params.district = filters.district;
    if (filters.date) params.date = filters.date;
    const { data } = await apiClient.get(`/api/mandi/prices/${encodeURIComponent(cropName)}`, { params });
    return data;
  },
  async getMandiMarkets(state, district) {
    const params = {};
    if (state) params.state = state;
    if (district) params.district = district;
    const { data } = await apiClient.get('/api/mandi/markets', { params });
    return data;
  },

  // Planner
  async getActivities(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/planner/activities', { params: { page, size } });
    return data;
  },
  async getActivityById(id) {
    const { data } = await apiClient.get(`/api/planner/activities/${id}`);
    return data;
  },
  async createActivity(payload) {
    const { data } = await apiClient.post('/api/planner/activities', payload);
    return data;
  },
  async updateActivity(id, payload) {
    const { data } = await apiClient.put(`/api/planner/activities/${id}`, payload);
    return data;
  },
  async deleteActivity(id) {
    const { data } = await apiClient.delete(`/api/planner/activities/${id}`);
    return data;
  },

  // Finance
  async getExpenses(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/finance/expenses', { params: { page, size } });
    return data;
  },
  async createExpense(payload) {
    const { data } = await apiClient.post('/api/finance/expenses', payload);
    return data;
  },
  async updateExpense(id, payload) {
    const { data } = await apiClient.put(`/api/finance/expenses/${id}`, payload);
    return data;
  },
  async deleteExpense(id) {
    const { data } = await apiClient.delete(`/api/finance/expenses/${id}`);
    return data;
  },
  async getIncome(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/finance/income', { params: { page, size } });
    return data;
  },
  async createIncome(payload) {
    const { data } = await apiClient.post('/api/finance/income', payload);
    return data;
  },
  async getFinanceSummary(startDate, endDate) {
    const params = {};
    if (startDate) params.startDate = startDate;
    if (endDate) params.endDate = endDate;
    const { data } = await apiClient.get('/api/finance/summary', { params });
    return data;
  },

  // Government Schemes
  async getSchemes(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/schemes', { params: { page, size } });
    return data;
  },
  async getSchemeById(id) {
    const { data } = await apiClient.get(`/api/schemes/${id}`);
    return data;
  },
  async searchSchemes({ query, state, page = 0, size = 20 } = {}) {
    const params = { page, size };
    if (query) params.query = query;
    if (state) params.state = state;
    const { data } = await apiClient.get('/api/schemes/search', { params });
    return data;
  },

  // Notifications
  async getNotifications(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/notifications', { params: { page, size } });
    return data;
  },
  async getUnreadNotifications() {
    const { data } = await apiClient.get('/api/notifications/unread');
    return data;
  },
  async markNotificationRead(id) {
    const { data } = await apiClient.patch(`/api/notifications/${id}/read`);
    return data;
  },
  async markAllNotificationsRead() {
    const { data } = await apiClient.patch('/api/notifications/read-all');
    return data;
  },
  async deleteNotification(id) {
    const { data } = await apiClient.delete(`/api/notifications/${id}`);
    return data;
  },

  // Reports
  async getFarmReport() {
    const { data } = await apiClient.get('/api/reports/farm-summary');
    return data;
  },
  async getCropReport(startDate, endDate) {
    const params = {};
    if (startDate) params.startDate = startDate;
    if (endDate) params.endDate = endDate;
    const { data } = await apiClient.get('/api/reports/crop-summary', { params });
    return data;
  },
  async getFinancialReport(startDate, endDate) {
    const params = {};
    if (startDate) params.startDate = startDate;
    if (endDate) params.endDate = endDate;
    const { data } = await apiClient.get('/api/reports/financial-summary', { params });
    return data;
  },
  async getYieldReport(startDate, endDate) {
    const params = {};
    if (startDate) params.startDate = startDate;
    if (endDate) params.endDate = endDate;
    const { data } = await apiClient.get('/api/reports/yield-summary', { params });
    return data;
  },

  // Assistant
  async sendAssistantMessage(payload) {
    const { data } = await apiClient.post('/api/assistant/chat', payload);
    return data;
  },
  async getAssistantHistory(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/assistant/history', { params: { page, size } });
    return data;
  },
};
