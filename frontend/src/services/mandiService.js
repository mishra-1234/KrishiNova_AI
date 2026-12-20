import apiClient from './apiClient';

export const mandiService = {
  async getMandiPrices(filters = {}) {
    const params = {
      page: filters.page ?? 0,
      size: filters.size ?? 20,
    };
    if (filters.state) params.state = filters.state;
    if (filters.district) params.district = filters.district;
    if (filters.market) params.market = filters.market;
    if (filters.commodity) params.commodity = filters.commodity;
    if (filters.fromDate) params.fromDate = filters.fromDate;
    if (filters.toDate) params.toDate = filters.toDate;
    const { data } = await apiClient.get('/api/mandi-prices', {
      params,
      timeout: 20000,
    });
    return data;
  },

  async getStates() {
    const { data } = await apiClient.get('/api/mandi-prices/states', { timeout: 15000 });
    return data;
  },

  async getDistricts(state) {
    const { data } = await apiClient.get('/api/mandi-prices/districts', {
      params: { state },
      timeout: 15000,
    });
    return data;
  },

  async getMarkets(state, district) {
    const params = {};
    if (state) params.state = state;
    if (district) params.district = district;
    const { data } = await apiClient.get('/api/mandi-prices/markets', {
      params,
      timeout: 15000,
    });
    return data;
  },

  async getCommodities(state) {
    const params = {};
    if (state) params.state = state;
    const { data } = await apiClient.get('/api/mandi-prices/commodities', {
      params,
      timeout: 15000,
    });
    return data;
  },

  async compareMandiPrices({ commodity, state, district, fromDate, toDate }) {
    const params = { commodity };
    if (state) params.state = state;
    if (district) params.district = district;
    if (fromDate) params.fromDate = fromDate;
    if (toDate) params.toDate = toDate;
    const { data } = await apiClient.get('/api/mandi-prices/compare', {
      params,
      timeout: 20000,
    });
    return data;
  },
};
