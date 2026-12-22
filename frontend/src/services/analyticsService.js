import api from "./api";

// Get complete analytics dashboard
export const getAnalyticsDashboard = async () => {
  const response = await api.get("/api/analytics/dashboard");
  return response.data;
};

// Get analytics summary
export const getAnalyticsSummary = async () => {
  const response = await api.get("/api/analytics/summary");
  return response.data;
};

// Get platform comparison
export const getPlatformComparison = async () => {
  const response = await api.get("/api/analytics/platform-comparison");
  return response.data;
};

// Get all analytics snapshots
export const getAllAnalytics = async () => {
  const response = await api.get("/api/analytics");
  return response.data;
};

// Get analytics for a specific account
export const getAccountAnalytics = async (accountId) => {
  const response = await api.get(`/api/analytics/account/${accountId}`);
  return response.data;
};

// Get account analytics history
export const getAccountAnalyticsHistory = async (accountId) => {
  const response = await api.get(
    `/api/analytics/account/${accountId}/history`
  );
  return response.data;
};

// Get follower growth
export const getFollowerGrowth = async (accountId) => {
  const response = await api.get(
    `/api/analytics/account/${accountId}/growth`
  );
  return response.data;
};

// Get analytics trends with pagination
export const getAnalyticsTrends = async (
  accountId,
  startDate,
  endDate,
  page = 0,
  size = 10
) => {
  const response = await api.get(
    `/api/analytics/account/${accountId}/trends`,
    {
      params: { startDate, endDate, page, size },
    }
  );

  return response.data;
};

// Get growth for a selected period
export const getPeriodGrowth = async (
  accountId,
  startDate,
  endDate
) => {
  const response = await api.get(
    `/api/analytics/account/${accountId}/period-growth`,
    {
      params: { startDate, endDate },
    }
  );

  return response.data;
};

// Get analytics by platform
export const getPlatformAnalytics = async (platform) => {
  const response = await api.get(
    `/api/analytics/platform/${platform}`
  );

  return response.data;
};

// Get analytics within a date range
export const getAnalyticsByDateRange = async (
  startDate,
  endDate
) => {
  const response = await api.get("/api/analytics/date-range", {
    params: { startDate, endDate },
  });

  return response.data;
};

// Export analytics report
export const exportAnalytics = async (format, startDate, endDate) => {
  const params = {};

  if (startDate && endDate) {
    params.startDate = startDate;
    params.endDate = endDate;
  }

  const response = await api.get(
    `/api/analytics/export/${format}`,
    {
      params,
      responseType: "blob",
    }
  );

  return response.data;
};

// Export analytics for a specific account
export const exportAccountAnalytics = async (
  accountId,
  format,
  startDate,
  endDate
) => {
  const params = {};

  if (startDate && endDate) {
    params.startDate = startDate;
    params.endDate = endDate;
  }

  const response = await api.get(
    `/api/analytics/export/account/${accountId}/${format}`,
    {
      params,
      responseType: "blob",
    }
  );

  return response.data;
};
