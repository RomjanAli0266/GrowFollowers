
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
