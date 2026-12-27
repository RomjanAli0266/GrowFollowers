
import { useEffect, useState } from "react";

import {
  LayoutDashboard,
  Users,
  Link as LinkIcon,
  ChartNoAxesCombined,
  Settings,
  LogOut,
  ShieldCheck,
  ClipboardList,
  Target,
  Bell,
  Check,
  X,
  Trash2,
} from "lucide-react";

import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { logoutUser } from "../services/authService";

import {
  getNotifications,
  getNotificationPreferences,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  deleteNotification,
} from "../services/notificationService";

import "./DashboardLayout.css";

function DashboardLayout() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  const user = JSON.parse(localStorage.getItem("user") || "null");
  const isAdmin = user?.role === "ADMIN";

  const [notifications, setNotifications] = useState([]);
  const [showNotifications, setShowNotifications] = useState(false);
  const [notificationFilter, setNotificationFilter] = useState("ALL");

  const [notificationsEnabled, setNotificationsEnabled] = useState(
    localStorage.getItem("growfollowers_notifications") !== "false"
  );

  const unreadCount = notifications.filter(
    (notification) => !notification.read
  ).length;

  const filteredNotifications = notifications.filter((notification) => {
    if (notificationFilter === "UNREAD") return !notification.read;
    if (notificationFilter === "READ") return notification.read;
    return true;
  });

  const handleLogout = () => {
    logoutUser();
    navigate("/", { replace: true });
  };

  // Load backend preferences and notifications.
  useEffect(() => {
    let mounted = true;

    const loadNotifications = async () => {
      try {
        const preferences = await getNotificationPreferences();

        if (!mounted) return;

        const enabled = preferences.notificationsEnabled ?? true;

        setNotificationsEnabled(enabled);

        localStorage.setItem(
          "growfollowers_notifications",
          JSON.stringify(enabled)
        );

        if (!enabled) {
          setNotifications([]);
          setShowNotifications(false);
          return;
        }

        const data = await getNotifications();

        if (mounted) {
          setNotifications(Array.isArray(data) ? data : []);
        }
      } catch (error) {
        console.error(
          "Unable to load notification preferences or notifications:",
          error
        );

        // Retain the last known preference if the backend is unavailable.
        if (!mounted) return;

        const enabled =
          localStorage.getItem("growfollowers_notifications") !== "false";

        setNotificationsEnabled(enabled);

        if (!enabled) {
          setNotifications([]);
          setShowNotifications(false);
        }
      }
    };

    loadNotifications();

    const intervalId = setInterval(loadNotifications, 30000);

    return () => {
      mounted = false;
      clearInterval(intervalId);
    };
  }, []);

  // Mark one notification as read.
  const handleMarkAsRead = async (notificationId) => {
    try {
      const updated = await markNotificationAsRead(notificationId);

      setNotifications((previous) =>
        previous.map((notification) =>
          notification.id === notificationId ? updated : notification
        )
      );
    } catch (error) {
      console.error("Unable to mark notification as read:", error);
    }
  };

  // Mark all notifications as read.
  const handleMarkAllAsRead = async () => {
    try {
      await markAllNotificationsAsRead();

      setNotifications((previous) =>
        previous.map((notification) => ({
          ...notification,
          read: true,
        }))
      );
    } catch (error) {
      console.error("Unable to mark all notifications as read:", error);
    }
  };

  // Delete one notification.
  const handleDeleteNotification = async (notificationId) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this notification?"
    );

    if (!confirmed) return;

    try {
      await deleteNotification(notificationId);

      setNotifications((previous) =>
        previous.filter(
          (notification) => notification.id !== notificationId
        )
      );
    } catch (error) {
      console.error("Unable to delete notification:", error);
    }
  };

  return (
    <div className="dashboard-layout">
      <aside className="dashboard-sidebar">
        <div className="dashboard-brand">
          <ChartNoAxesCombined size={25} />
          <span>GrowFollowers</span>
        </div>

        <nav className="dashboard-nav" aria-label={t("mainNavigation")}>
          <NavLink to="/dashboard" end>
            <LayoutDashboard size={19} />
            <span>{t("dashboard")}</span>
          </NavLink>

          {isAdmin && (
            <>
              <NavLink to="/admin/users">
                <ShieldCheck size={19} />
                <span>{t("manageUsers")}</span>
              </NavLink>

              <NavLink to="/admin/activity-logs">
                <ClipboardList size={19} />
                <span>{t("activityLog")}</span>
              </NavLink>
            </>
          )}

          <NavLink to="/audience">
            <Users size={19} />
            <span>{t("audience")}</span>
          </NavLink>

          <NavLink to="/social-accounts">
            <LinkIcon size={19} />
            <span>{t("socialAccounts")}</span>
          </NavLink>

          <NavLink to="/analytics">
            <ChartNoAxesCombined size={19} />
            <span>{t("analytics")}</span>
          </NavLink>

          <NavLink to="/goals">
            <Target size={19} />
            <span>{t("growthGoals")}</span>
          </NavLink>

          <NavLink to="/notifications">
            <Bell size={19} />
            <span>{t("notificationHistory")}</span>
          </NavLink>

          <NavLink to="/settings">
            <Settings size={19} />
            <span>{t("settings")}</span>
          </NavLink>
        </nav>

        <button
          type="button"
          className="dashboard-logout"
          onClick={handleLogout}
          aria-label={t("logout")}
        >
          <LogOut size={19} />
          <span>{t("logout")}</span>
        </button>
      </aside>

      <main className="dashboard-layout-main">
        <header className="dashboard-topbar">
          <div className="dashboard-topbar-spacer" />

          {notificationsEnabled && (
            <div className="notification-wrapper">
              <button
                type="button"
                className="notification-bell"
                onClick={() =>
                  setShowNotifications((previous) => !previous)
                }
                aria-label={`Notifications, ${unreadCount} unread`}
                aria-expanded={showNotifications}
              >
                <Bell size={21} />

                {unreadCount > 0 && (
                  <span className="notification-count">
                    {unreadCount > 99 ? "99+" : unreadCount}
                  </span>
                )}
              </button>

              {showNotifications && (
                <div className="notification-dropdown">
                  <div className="notification-header">
                    <div>
                      <h3>Notifications</h3>
                      <span>{unreadCount} unread</span>
                    </div>

                    {unreadCount > 0 && (
                      <button
                        type="button"
                        className="notification-mark-all-button"
                        onClick={handleMarkAllAsRead}
                      >
                        Mark all as read
                      </button>
                    )}

                    <button
                      type="button"
                      className="notification-close"
                      onClick={() => setShowNotifications(false)}
                      aria-label="Close notifications"
                    >
                      <X size={18} />
                    </button>
                  </div>

                  <div className="notification-filters">
                    <button
                      type="button"
                      className={
                        notificationFilter === "ALL" ? "active" : ""
                      }
                      onClick={() => setNotificationFilter("ALL")}
                    >
                      All
                    </button>

                    <button
                      type="button"
                      className={
                        notificationFilter === "UNREAD" ? "active" : ""
                      }
                      onClick={() => setNotificationFilter("UNREAD")}
                    >
                      Unread
                    </button>

                    <button
                      type="button"
                      className={
                        notificationFilter === "READ" ? "active" : ""
                      }
                      onClick={() => setNotificationFilter("READ")}
                    >
                      Read
                    </button>
                  </div>

                  <div className="notification-list">
                    {filteredNotifications.length === 0 ? (
                      <div className="notification-empty">
                        <Bell size={25} />
                        <p>No notifications yet</p>
                        <span>
                          Goal completion alerts will appear here.
                        </span>
                      </div>
                    ) : (
                      filteredNotifications.map((notification) => (
                        <div
                          key={notification.id}
                          className={`notification-item ${
                            notification.read ? "read" : "unread"
                          }`}
                        >
                          <div className="notification-item-content">
                            <strong>{notification.title}</strong>
                            <p>{notification.message}</p>
                            <small>
                              {new Date(
                                notification.createdAt
                              ).toLocaleString()}
                            </small>
                          </div>

                          {!notification.read && (
                            <button
                              type="button"
                              className="notification-read-button"
                              onClick={() =>
                                handleMarkAsRead(notification.id)
                              }
                              aria-label="Mark as read"
                              title="Mark as read"
                            >
                              <Check size={17} />
                            </button>
                          )}

                          <button
                            type="button"
                            className="notification-delete-button"
                            onClick={() =>
                              handleDeleteNotification(notification.id)
                            }
                            aria-label="Delete notification"
                            title="Delete notification"
                          >
                            <Trash2 size={17} />
                          </button>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>
          )}
        </header>

        <Outlet />
      </main>
    </div>
  );
}

export default DashboardLayout;
