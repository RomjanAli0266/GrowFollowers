
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Bell,
  Check,
  Trash2,
  RefreshCw,
  Search,
  Clock,
} from "lucide-react";
import { useTranslation } from "react-i18next";

import {
  getNotifications,
  markNotificationAsRead,
  deleteNotification,
} from "../services/notificationService";

import { logoutUser } from "../services/authService";

import "./Notifications.css";

function Notifications() {
  const { t } = useTranslation();

  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [sortOrder, setSortOrder] = useState("NEWEST");

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data = await getNotifications();
      setNotifications(Array.isArray(data) ? data : []);
    } catch (err) {
      if ([401, 403].includes(err.response?.status)) {
        logoutUser();
        window.location.href = "/";
        return;
      }

      setError(
        err.response?.data?.message ||
          t("notificationLoadError")
      );
    } finally {
      setLoading(false);
    }
  }, [t]);

  // Initial notifications loading
  useEffect(() => {
    let active = true;

    const loadInitialNotifications = async () => {
      try {
        const data = await getNotifications();

        if (active) {
          setNotifications(Array.isArray(data) ? data : []);
          setError("");
        }
      } catch (err) {
        if (!active) return;

        if ([401, 403].includes(err.response?.status)) {
          logoutUser();
          window.location.href = "/";
          return;
        }

        setError(
          err.response?.data?.message ||
            t("notificationLoadError")
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadInitialNotifications();

    return () => {
      active = false;
    };
  }, [t]);

  const filteredNotifications = useMemo(() => {
    let result = [...notifications];

    if (filter === "READ") {
      result = result.filter((item) => item.read);
    } else if (filter === "UNREAD") {
      result = result.filter((item) => !item.read);
    }

    const query = search.trim().toLowerCase();

    if (query) {
      result = result.filter(
        (item) =>
          item.title?.toLowerCase().includes(query) ||
          item.message?.toLowerCase().includes(query)
      );
    }

    result.sort((a, b) => {
      const dateA = new Date(a.createdAt).getTime();
      const dateB = new Date(b.createdAt).getTime();

      return sortOrder === "NEWEST"
        ? dateB - dateA
        : dateA - dateB;
    });

    return result;
  }, [notifications, filter, search, sortOrder]);

  const unreadCount = notifications.filter(
    (item) => !item.read
  ).length;

  const handleMarkAsRead = async (id) => {
    try {
      const updated = await markNotificationAsRead(id);

      setNotifications((previous) =>
        previous.map((item) =>
          item.id === id ? updated : item
        )
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          t("markNotificationReadError")
      );
    }
  };

  const handleDelete = async (id) => {
    const confirmed = window.confirm(
      t("confirmDeleteNotification")
    );

    if (!confirmed) return;

    try {
      await deleteNotification(id);

      setNotifications((previous) =>
        previous.filter((item) => item.id !== id)
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          t("deleteNotificationError")
      );
    }
  };

  return (
    <main className="notifications-page">
      <header className="notifications-page-header">
        <div>
          <h1>{t("notificationHistory")}</h1>
          <p>{t("notificationHistoryDescription")}</p>
        </div>

        <button
          type="button"
          className="notifications-refresh"
          onClick={loadNotifications}
          disabled={loading}
        >
          <RefreshCw size={17} />
          {t("refresh")}
        </button>
      </header>

      <section className="notifications-stats">
        <div className="notification-stat-card">
          <Bell size={22} />
          <div>
            <span>{t("totalNotifications")}</span>
            <strong>{notifications.length}</strong>
          </div>
        </div>

        <div className="notification-stat-card">
          <Clock size={22} />
          <div>
            <span>{t("unreadNotifications")}</span>
            <strong>{unreadCount}</strong>
          </div>
        </div>

        <div className="notification-stat-card">
          <Check size={22} />
          <div>
            <span>{t("readNotifications")}</span>
            <strong>{notifications.length - unreadCount}</strong>
          </div>
        </div>
      </section>

      {error && (
        <div className="notifications-error">
          {error}
        </div>
      )}

      <section className="notifications-content">
        <div className="notifications-toolbar">
          <div className="notifications-search">
            <Search size={18} />
            <input
              type="search"
              placeholder={t("searchNotifications")}
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>

          <select
            value={filter}
            onChange={(event) => setFilter(event.target.value)}
            aria-label={t("filterNotifications")}
          >
            <option value="ALL">{t("allNotifications")}</option>
            <option value="UNREAD">{t("unread")}</option>
            <option value="READ">{t("read")}</option>
          </select>

          <select
            value={sortOrder}
            onChange={(event) => setSortOrder(event.target.value)}
            aria-label={t("sortNotifications")}
          >
            <option value="NEWEST">{t("newestFirst")}</option>
            <option value="OLDEST">{t("oldestFirst")}</option>
          </select>
        </div>

        {loading ? (
          <div className="notifications-empty">
            {t("loadingNotificationHistory")}
          </div>
        ) : filteredNotifications.length === 0 ? (
          <div className="notifications-empty">
            <Bell size={36} />
            <h3>{t("noNotificationsFound")}</h3>
            <p>{t("changeSearchOrFilter")}</p>
          </div>
        ) : (
          <div className="notifications-history-list">
            {filteredNotifications.map((notification) => (
              <article
                className={`notification-history-card ${
                  notification.read ? "read" : "unread"
                }`}
                key={notification.id}
              >
                <div className="notification-history-icon">
                  <Bell size={21} />
                </div>

                <div className="notification-history-details">
                  <div className="notification-history-title">
                    <h3>{notification.title}</h3>

                    <span
                      className={
                        notification.read
                          ? "history-status read"
                          : "history-status unread"
                      }
                    >
                      {notification.read
                        ? t("read")
                        : t("unread")}
                    </span>
                  </div>

                  <p>{notification.message}</p>

                  <small>
                    {new Date(
                      notification.createdAt
                    ).toLocaleString()}
                  </small>
                </div>

                <div className="notification-history-actions">
                  {!notification.read && (
                    <button
                      type="button"
                      className="history-read-button"
                      onClick={() =>
                        handleMarkAsRead(notification.id)
                      }
                      title={t("markAsRead")}
                      aria-label={t("markAsRead")}
                    >
                      <Check size={18} />
                    </button>
                  )}

                  <button
                    type="button"
                    className="history-delete-button"
                    onClick={() =>
                      handleDelete(notification.id)
                    }
                    title={t("deleteNotification")}
                    aria-label={t("deleteNotification")}
                  >
                    <Trash2 size={18} />
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}

        {!loading && filteredNotifications.length > 0 && (
          <div className="notifications-results-count">
            {t("showingNotifications", {
              shown: filteredNotifications.length,
              total: notifications.length,
            })}
          </div>
        )}
      </section>
    </main>
  );
}

export default Notifications;
