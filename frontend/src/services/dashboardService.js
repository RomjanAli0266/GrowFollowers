
import api from "./api";

// Fetch Admin Dashboard statistics
export const getDashboardStats = async () => {
  const response = await api.get("/api/users/dashboard/stats");

  return response.data;
};
