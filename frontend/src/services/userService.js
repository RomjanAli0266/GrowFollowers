
import api from "./api";

// Fetch the currently logged-in user's profile
export const getUserProfile = async () => {
  const response = await api.get("/api/users/profile");
  return response.data;
};

// Update the currently logged-in user's profile
export const updateUserProfile = async (profileData) => {
  const response = await api.put("/api/users/profile", profileData);
  return response.data;
};

// Change the currently logged-in user's password
export const changeUserPassword = async (passwordData) => {
  const response = await api.put(
    "/api/users/change-password",
    passwordData
  );
  return response.data;
};
