
import api from "./api";

// Fetch notifications for the logged-in user.
export const getNotifications = async () => {
  const response = await api.get("/api/notifications");
  return response.data;
};

// Mark one notification as read.
export const markNotificationAsRead = async (notificationId) => {
  const response = await api.patch(
    `/api/notifications/${notificationId}/read`
  );

  return response.data;
};

// Mark all notifications as read.
export const markAllNotificationsAsRead = async () => {
  const response = await api.patch("/api/notifications/read-all");
  return response.data;
};

// Delete one notification.
export const deleteNotification = async (notificationId) => {
  await api.delete(`/api/notifications/${notificationId}`);
};

// Fetch notification preferences.
export const getNotificationPreferences = async () => {
  const response = await api.get("/api/notifications/preferences");
  return response.data;
};

// Update notification preferences.
export const updateNotificationPreferences = async (preferences) => {
  const response = await api.put(
    "/api/notifications/preferences",
    preferences
  );

  return response.data;
};
