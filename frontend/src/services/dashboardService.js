
import api from "./api";

export const getDashboardStats = async () => {
  const response = await api.get("/api/users/dashboard/stats");
  return response.data;
};

// Get daily user registration trends
export const getRegistrationTrends = async (startDate, endDate) => {
  const response = await api.get(
    "/api/users/dashboard/registration-trends",
    {
      params: {
        startDate,
        endDate,
      },
    }
  );

  return response.data;
};

// Get registration counts grouped by acquisition source
export const getAcquisitionSourceStats = async () => {
  const response = await api.get(
    "/api/admin/analytics/acquisition-sources"
  );

  return response.data;
};

// Get monthly registration counts grouped by acquisition source
export const getMonthlyAcquisitionStats = async () => {
  const response = await api.get(
    "/api/admin/analytics/monthly-acquisition"
  );

  return response.data;
};
