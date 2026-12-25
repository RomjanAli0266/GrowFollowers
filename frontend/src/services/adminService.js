
import api from "./api";

// Get all registered users
export const getAllUsers = async () => {
  const response = await api.get("/api/admin/users");
  return response.data;
};

// Update a user's role
export const updateUserRole = async (userId, role) => {
  const response = await api.put(
    `/api/admin/users/${userId}/role`,
    { role }
  );

  return response.data;
};

// Activate or deactivate a user account
export const updateUserStatus = async (userId, active) => {
  const response = await api.put(
    `/api/admin/users/${userId}/status`,
    { active }
  );

  return response.data;
};

// Get referral analytics summary
export const getReferralAnalyticsSummary = async () => {
  const response = await api.get(
    "/api/admin/analytics/referrals/summary"
  );

  return response.data;
};

// Get top referrers
export const getTopReferrers = async () => {
  const response = await api.get(
    "/api/admin/analytics/referrals/top-referrers"
  );

  return response.data;
};

// Get daily referral registration history
export const getReferralRegistrationHistory = async (
  startDate,
  endDate
) => {
  const response = await api.get(
    "/api/admin/analytics/referrals/history",
    {
      params: {
        startDate,
        endDate,
      },
    }
  );

  return response.data;
};

// Get paginated and filtered admin activity logs
export const getAdminActivityLogs = async (
  page = 0,
  size = 20,
  filters = {}
) => {
  const params = {
    page,
    size,
  };

  Object.entries(filters).forEach(([key, value]) => {
    if (
      value !== null &&
      value !== undefined &&
      String(value).trim() !== ""
    ) {
      params[key] = String(value).trim();
    }

    Object.entries(filters).forEach(([key, value]) => {
      if (
        value !== null &&
        value !== undefined &&
        String(value).trim() !== ""
      ) {
        params[key] = String(value).trim();
      }
    });
  });

  const response = await api.get("/api/admin/activity-logs", {
    params,
  });

  return response.data;
};
