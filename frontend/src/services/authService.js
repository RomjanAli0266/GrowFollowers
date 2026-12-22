
import api from "./api";

// Register a new user
export const registerUser = async (userData) => {
  const response = await api.post("/api/users/register", userData);
  return response.data;
};

// Login an existing user
export const loginUser = async (credentials) => {
  const response = await api.post("/api/users/login", credentials);

  const userData = response.data;

  // Save JWT token
  localStorage.setItem("accessToken", userData.accessToken);

  // Save logged-in user information and role
  const user = {
    userId: userData.userId,
    fullName: userData.fullName,
    email: userData.email,
    role: userData.role,
  };

  localStorage.setItem("user", JSON.stringify(user));

  return userData;
};

// Get logged-in user's profile
export const getUserProfile = async () => {
  const response = await api.get("/api/users/profile");
  return response.data;
};

// Logout
export const logoutUser = () => {
  localStorage.removeItem("accessToken");
  localStorage.removeItem("user");
};

// Temporary invalid JWT testing
export const testInvalidToken = async () => {
  localStorage.setItem("accessToken", "invalid-test-token");

  try {
    await api.get("/api/users/profile");
  } catch (error) {
    console.log("HTTP Status:", error.response?.status);
    console.log(
      "Token after request:",
      localStorage.getItem("accessToken")
    );
  }
};
