import api from "./api";

// Get all growth goals for the logged-in user
export const getGoals = async () => {
  const response = await api.get("/api/goals");
  return response.data;
};

// Get one growth goal
export const getGoalById = async (goalId) => {
  const response = await api.get(`/api/goals/${goalId}`);
  return response.data;
};

// Create a growth goal
export const createGoal = async (goalData) => {
  const response = await api.post("/api/goals", goalData);
  return response.data;
};

// Update a growth goal
export const updateGoal = async (goalId, goalData) => {
  const response = await api.put(`/api/goals/${goalId}`, goalData);
  return response.data;
};

// Delete a growth goal
export const deleteGoal = async (goalId) => {
  await api.delete(`/api/goals/${goalId}`);
};