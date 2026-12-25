
import { useCallback, useEffect, useState } from "react";
import {
  Users,
  UserCheck,
  ShieldCheck,
  RefreshCw,
  UserRound,
  Shield,
  Activity,
  UserX,
  Clock,
  History,
  Gift,
  TrendingUp,
  CalendarDays,
  Award,
  Link2,
} from "lucide-react";

import { getDashboardStats } from "../services/dashboardService";
import {
  getAdminActivityLogs,
  getReferralAnalyticsSummary,
  getTopReferrers,
  getReferralRegistrationHistory,
} from "../services/adminService";

import RegistrationTrendChart from "../components/RegistrationTrendChart";
import UserStatusChart from "../components/UserStatusChart";
import UserGrowthInsights from "../components/UserGrowthInsights";
import AcquisitionAnalytics from "../components/AcquisitionAnalytics";

import "./AdminDashboard.css";

const toDateInputValue = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
};

const getInitialDateRange = () => {
  const end = new Date();
  const start = new Date();

  start.setDate(start.getDate() - 29);

  return {
    startDate: toDateInputValue(start),
    endDate: toDateInputValue(end),
  };
};

const formatChartDate = (dateValue) => {
  if (!dateValue) return "";

  const [year, month, day] = String(dateValue)
    .split("-")
    .map(Number);

  if (!year || !month || !day) return "";

  return new Date(year, month - 1, day).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
  });
};

function AdminDashboard() {
  const [stats, setStats] = useState({
    totalUsers: 0,
    totalNormalUsers: 0,
    totalAdmins: 0,
    activeUsers: 0,
    inactiveUsers: 0,
  });

  const [activities, setActivities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [activityLoading, setActivityLoading] = useState(true);
  const [error, setError] = useState("");
  const [activityError, setActivityError] = useState("");

  // Referral analytics state
  const initialDateRange = getInitialDateRange();

  const [dateRange, setDateRange] = useState(initialDateRange);
  const [appliedDateRange, setAppliedDateRange] = useState(initialDateRange);

  const [referralSummary, setReferralSummary] = useState({
    totalRegistrations: 0,
    successfulReferrals: 0,
    referralRegistrationPercentage: 0,
  });

  const [topReferrers, setTopReferrers] = useState([]);
  const [referralHistory, setReferralHistory] = useState([]);
  const [referralLoading, setReferralLoading] = useState(true);
  const [referralError, setReferralError] = useState("");

  const fetchStats = useCallback(async (isActive = () => true) => {
    try {
      setRefreshing(true);
      setError("");

      const data = await getDashboardStats();

      if (!isActive()) return;

      setStats({
        totalUsers: Number(data.totalUsers) || 0,
        totalNormalUsers: Number(data.totalNormalUsers) || 0,
        totalAdmins: Number(data.totalAdmins) || 0,
        activeUsers: Number(data.activeUsers) || 0,
        inactiveUsers: Number(data.inactiveUsers) || 0,
      });
    } catch (err) {
      console.error("Dashboard statistics error:", err);

      if (isActive()) {
        setError(
          err.response?.data?.message ||
            "Unable to load dashboard statistics. Please try again."
        );
      }
    } finally {
      if (isActive()) {
        setLoading(false);
        setRefreshing(false);
      }
    }
  }, []);

  const fetchActivities = useCallback(async (isActive = () => true) => {
    try {
      setActivityLoading(true);
      setActivityError("");

      const data = await getAdminActivityLogs(0, 5);

      if (!isActive()) return;

      setActivities(Array.isArray(data.content) ? data.content : []);
    } catch (err) {
      console.error("Recent admin activities error:", err);

      if (isActive()) {
        setActivityError(
          err.response?.data?.message ||
            "Unable to load recent administrator activities."
        );
      }
    } finally {
      if (isActive()) {
        setActivityLoading(false);
      }
    }
  }, []);

  const fetchReferralAnalytics = useCallback(
    async (isActive = () => true) => {
      try {
        setReferralLoading(true);
        setReferralError("");

        const [summary, referrers, history] = await Promise.all([
          getReferralAnalyticsSummary(),
          getTopReferrers(),
          getReferralRegistrationHistory(
            appliedDateRange.startDate,
            appliedDateRange.endDate
          ),
        ]);

        if (!isActive()) return;

        setReferralSummary({
          totalRegistrations: Number(summary.totalRegistrations) || 0,
          successfulReferrals: Number(summary.successfulReferrals) || 0,
          referralRegistrationPercentage:
            Number(summary.referralRegistrationPercentage) || 0,
        });

        setTopReferrers(Array.isArray(referrers) ? referrers : []);
        setReferralHistory(Array.isArray(history) ? history : []);
      } catch (err) {
        console.error("Referral analytics error:", err);

        if (isActive()) {
          setReferralError(
            err.response?.data?.message ||
              "Unable to load referral analytics. Please try again."
          );
        }
      } finally {
        if (isActive()) {
          setReferralLoading(false);
        }
      }
    },
    [appliedDateRange.startDate, appliedDateRange.endDate]
  );

  const refreshDashboard = () => {
    fetchStats();
    fetchActivities();
    fetchReferralAnalytics();
  };

  useEffect(() => {
    let active = true;

    const refresh = () => {
      fetchStats(() => active);
      fetchActivities(() => active);
      fetchReferralAnalytics(() => active);
    };

    refresh();

    const intervalId = window.setInterval(refresh, 60000);

    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, [fetchStats, fetchActivities, fetchReferralAnalytics]);

  const applyReferralDateRange = () => {
    if (!dateRange.startDate || !dateRange.endDate) {
      setReferralError("Please select both dates.");
      return;
    }

    if (dateRange.startDate > dateRange.endDate) {
      setReferralError("Start date cannot be after end date.");
      return;
    }

    setAppliedDateRange({ ...dateRange });
  };

  const totalUsers = stats.totalUsers;
  const normalUsers = stats.totalNormalUsers;
  const admins = stats.totalAdmins;
  const activeUsers = stats.activeUsers;
  const inactiveUsers = stats.inactiveUsers;

  const normalPercentage =
    totalUsers > 0 ? (normalUsers / totalUsers) * 100 : 0;

  const adminPercentage =
    totalUsers > 0 ? (admins / totalUsers) * 100 : 0;

  const statCards = [
    {
      title: "Total Users",
      value: totalUsers,
      description: "All registered accounts",
      icon: Users,
      type: "total",
    },
    {
      title: "Normal Users",
      value: normalUsers,
      description: "Standard platform accounts",
      icon: UserCheck,
      type: "users",
    },
    {
      title: "Total Admins",
      value: admins,
      description: "Platform administrators",
      icon: ShieldCheck,
      type: "admins",
    },
    {
      title: "Active Users",
      value: activeUsers,
      description: "Currently active accounts",
      icon: UserCheck,
      type: "active",
    },
    {
      title: "Inactive Users",
      value: inactiveUsers,
      description: "Deactivated accounts",
      icon: UserX,
      type: "inactive",
    },
  ];

  const referralCards = [
    {
      title: "Total Registrations",
      value: referralSummary.totalRegistrations,
      description: "All registered platform accounts",
      icon: Users,
      type: "total",
    },
    {
      title: "Successful Referrals",
      value: referralSummary.successfulReferrals,
      description: "Users registered through referral links",
      icon: Gift,
      type: "success",
    },
    {
      title: "Referral Share",
      value: `${referralSummary.referralRegistrationPercentage.toFixed(2)}%`,
      description: "Share of total registrations from referrals",
      icon: TrendingUp,
      type: "percentage",
    },
  ];

  const maxReferralRegistrations = Math.max(
    1,
    ...referralHistory.map((item) => Number(item.registrations) || 0)
  );

  const formatDate = (dateValue) => {
    if (!dateValue) return "Date unavailable";

    const date = new Date(dateValue);

    if (Number.isNaN(date.getTime())) {
      return "Date unavailable";
    }

    return date.toLocaleString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  };

  const getActivityDescription = (activity) => {
    if (activity.actionType === "ROLE_CHANGED") {
      return `Role changed from ${activity.oldValue} to ${activity.newValue}`;
    }

    if (activity.actionType === "ACCOUNT_STATUS_CHANGED") {
      return `Account ${
        activity.newValue === "ACTIVE" ? "activated" : "deactivated"
      }`;
    }

    return activity.actionType || "Administrator activity";
  };

  return (
    <main className="admin-dashboard-page">
      <header className="admin-dashboard-header">
        <div>
          <span className="admin-dashboard-eyebrow">
            <Activity size={14} />
            PLATFORM CONTROL CENTER
          </span>

          <h1>Admin Dashboard</h1>

          <p>Manage and monitor your GrowFollowers platform.</p>
        </div>

        <button
          className="admin-dashboard-refresh"
          onClick={refreshDashboard}
          disabled={refreshing || activityLoading || referralLoading}
          type="button"
        >
          <RefreshCw
            size={16}
            className={
              refreshing || activityLoading || referralLoading
                ? "admin-refresh-spinning"
                : ""
            }
          />
          {refreshing || activityLoading || referralLoading
            ? "Refreshing..."
            : "Refresh"}
        </button>
      </header>

      {error && (
        <div className="admin-dashboard-error" role="alert">
          <span>{error}</span>

          <button
            type="button"
            onClick={() => fetchStats()}
            disabled={refreshing}
          >
            Retry
          </button>
        </div>
      )}

      {/* PLATFORM OVERVIEW */}

      <section className="admin-dashboard-section">
        <div className="admin-dashboard-section-heading">
          <div>
            <h2>Platform Overview</h2>
            <p>Current registered account statistics.</p>
          </div>
        </div>

        <div className="admin-dashboard-stats">
          {statCards.map((card) => {
            const Icon = card.icon;

            return (
              <article
                className={`admin-dashboard-stat-card ${card.type}`}
                key={card.title}
              >
                <div className="admin-stat-card-top">
                  <div className="admin-stat-icon">
                    <Icon size={23} />
                  </div>

                  <span className="admin-stat-label">LIVE STAT</span>
                </div>

                <h3>{card.title}</h3>

                <h2>
                  {loading ? "..." : card.value.toLocaleString("en-IN")}
                </h2>

                <p>{card.description}</p>
              </article>
            );
          })}
        </div>
      </section>

      {/* USER DISTRIBUTION */}

      <section className="admin-dashboard-distribution">
        <div className="admin-distribution-heading">
          <div className="admin-distribution-icon">
            <Users size={21} />
          </div>

          <div>
            <h2>User Distribution</h2>
            <p>Breakdown of registered platform accounts.</p>
          </div>
        </div>

        {loading ? (
          <div className="admin-distribution-loading">
            Loading user distribution...
          </div>
        ) : (
          <>
            <div className="admin-distribution-total">
              <span>Total registered accounts</span>
              <strong>{totalUsers.toLocaleString("en-IN")}</strong>
            </div>

            <div
              className="admin-distribution-bar"
              role="img"
              aria-label={`${normalPercentage.toFixed(1)}% normal users and ${adminPercentage.toFixed(1)}% administrators`}
            >
              <div
                className="admin-distribution-users"
                style={{ width: `${normalPercentage}%` }}
              />

              <div
                className="admin-distribution-admins"
                style={{ width: `${adminPercentage}%` }}
              />
            </div>

            <div className="admin-distribution-legend">
              <div className="admin-legend-item">
                <span className="admin-legend-dot users-dot" />
                <UserRound size={17} />

                <div>
                  <span>Normal Users</span>
                  <strong>
                    {normalUsers.toLocaleString("en-IN")} (
                    {normalPercentage.toFixed(1)}%)
                  </strong>
                </div>
              </div>

              <div className="admin-legend-item">
                <span className="admin-legend-dot admins-dot" />
                <Shield size={17} />

                <div>
                  <span>Administrators</span>
                  <strong>
                    {admins.toLocaleString("en-IN")} (
                    {adminPercentage.toFixed(1)}%)
                  </strong>
                </div>
              </div>
            </div>
          </>
        )}
      </section>

      {/* EXISTING ANALYTICS */}

      <RegistrationTrendChart />

      <UserStatusChart
        activeUsers={activeUsers}
        inactiveUsers={inactiveUsers}
      />

      <UserGrowthInsights />
      <AcquisitionAnalytics />

      {/* REFERRAL ANALYTICS */}

      <section className="admin-referral-section">
        <div className="admin-referral-heading">
          <div className="admin-referral-title">
            <div className="admin-referral-icon">
              <Gift size={22} />
            </div>

            <div>
              <h2>Referral Analytics</h2>
              <p>Track referral registrations and top-performing referrers.</p>
            </div>
          </div>

          <span className="admin-referral-live-label">
            <span />
            LIVE ANALYTICS
          </span>
        </div>

        {referralError && (
          <div className="admin-referral-error" role="alert">
            <span>{referralError}</span>

            <button
              type="button"
              onClick={() => fetchReferralAnalytics()}
              disabled={referralLoading}
            >
              Retry
            </button>
          </div>
        )}

        <div className="admin-referral-stats">
          {referralCards.map((card) => {
            const Icon = card.icon;

            return (
              <article
                className={`admin-referral-stat-card ${card.type}`}
                key={card.title}
              >
                <div className="admin-referral-stat-top">
                  <div className="admin-referral-stat-icon">
                    <Icon size={21} />
                  </div>

                  <span>REFERRAL METRIC</span>
                </div>

                <h3>{card.title}</h3>

                <strong>
                  {referralLoading
                    ? "..."
                    : typeof card.value === "number"
                      ? card.value.toLocaleString("en-IN")
                      : card.value}
                </strong>

                <p>{card.description}</p>
              </article>
            );
          })}
        </div>

        <div className="admin-referral-content-grid">
          {/* TOP REFERRERS */}

          <div className="admin-referral-panel admin-top-referrers">
            <div className="admin-referral-panel-heading">
              <div>
                <h3>
                  <Award size={19} />
                  Top Referrers
                </h3>
                <p>Users bringing registrations to GrowFollowers.</p>
              </div>
            </div>

            {referralLoading ? (
              <div className="admin-referral-message">
                Loading top referrers...
              </div>
            ) : topReferrers.length === 0 ? (
              <div className="admin-referral-empty">
                <Users size={27} />
                <strong>No referrals yet</strong>
                <p>Successful referral registrations will appear here.</p>
              </div>
            ) : (
              <div className="admin-referrer-list">
                {topReferrers.map((referrer, index) => (
                  <article
                    className="admin-referrer-item"
                    key={referrer.userId}
                  >
                    <div className="admin-referrer-rank">
                      {index + 1}
                    </div>

                    <div className="admin-referrer-avatar">
                      <UserRound size={19} />
                    </div>

                    <div className="admin-referrer-details">
                      <strong>{referrer.fullName || "Unknown user"}</strong>

                      <span>{referrer.email || "Email unavailable"}</span>

                      <span className="admin-referrer-code">
                        <Link2 size={12} />
                        {referrer.referralCode || "No referral code"}
                      </span>
                    </div>

                    <div className="admin-referrer-count">
                      <strong>
                        {Number(referrer.successfulReferrals) || 0}
                      </strong>
                      <span>Referrals</span>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>

          {/* REFERRAL HISTORY */}

          <div className="admin-referral-panel admin-referral-history">
            <div className="admin-referral-panel-heading">
              <div>
                <h3>
                  <TrendingUp size={19} />
                  Referral Registration Trend
                </h3>
                <p>Daily successful referral registrations.</p>
              </div>
            </div>

            <div className="admin-referral-date-filter">
              <label>
                <span>From</span>
                <input
                  type="date"
                  value={dateRange.startDate}
                  max={dateRange.endDate || undefined}
                  onChange={(event) =>
                    setDateRange((previous) => ({
                      ...previous,
                      startDate: event.target.value,
                    }))
                  }
                />
              </label>

              <label>
                <span>To</span>
                <input
                  type="date"
                  value={dateRange.endDate}
                  min={dateRange.startDate || undefined}
                  max={toDateInputValue(new Date())}
                  onChange={(event) =>
                    setDateRange((previous) => ({
                      ...previous,
                      endDate: event.target.value,
                    }))
                  }
                />
              </label>

              <button
                type="button"
                onClick={applyReferralDateRange}
                disabled={referralLoading}
              >
                <CalendarDays size={15} />
                Apply
              </button>
            </div>

            {referralLoading ? (
              <div className="admin-referral-message">
                Loading referral history...
              </div>
            ) : referralHistory.length === 0 ? (
              <div className="admin-referral-empty">
                <TrendingUp size={27} />
                <strong>No history available</strong>
                <p>No referral history was returned for this date range.</p>
              </div>
            ) : (
              <>
                <div className="admin-referral-chart-summary">
                  <span>Daily registrations</span>
                  <strong>
                    {referralHistory.reduce(
                      (total, item) =>
                        total + (Number(item.registrations) || 0),
                      0
                    )}
                  </strong>
                </div>

                <div className="admin-referral-chart">
                  {referralHistory.map((item) => {
                    const registrations =
                      Number(item.registrations) || 0;

                    const barHeight =
                      registrations > 0
                        ? Math.max(
                            5,
                            (registrations / maxReferralRegistrations) * 140
                          )
                        : 3;

                    return (
                      <div
                        className="admin-referral-chart-column"
                        key={item.date}
                        title={`${formatChartDate(item.date)}: ${registrations} registrations`}
                      >
                        <strong>{registrations}</strong>

                        <div className="admin-referral-chart-bar-area">
                          <div
                            className={`admin-referral-chart-bar ${
                              registrations === 0 ? "zero" : ""
                            }`}
                            style={{ height: `${barHeight}px` }}
                          />
                        </div>

                        <span>{formatChartDate(item.date)}</span>
                      </div>
                    );
                  })}
                </div>
              </>
            )}
          </div>
        </div>
      </section>

      {/* RECENT ADMIN ACTIVITIES */}

      <section className="admin-dashboard-activities">
        <div className="admin-activities-heading">
          <div className="admin-activities-title">
            <div className="admin-activities-icon">
              <History size={21} />
            </div>

            <div>
              <h2>Recent Admin Activities</h2>
              <p>Latest administrator actions on the platform.</p>
            </div>
          </div>

          <span className="admin-activities-count">
            {activities.length} Recent
          </span>
        </div>

        {activityLoading ? (
          <div className="admin-activities-message">
            Loading recent activities...
          </div>
        ) : activityError ? (
          <div className="admin-activities-message error" role="alert">
            <span>{activityError}</span>
            <button type="button" onClick={() => fetchActivities()}>
              Retry
            </button>
          </div>
        ) : activities.length === 0 ? (
          <div className="admin-activities-empty">
            <Activity size={25} />
            <strong>No administrator activities yet</strong>
            <p>
              Successful role changes and account status updates will
              appear here.
            </p>
          </div>
        ) : (
          <div className="admin-activities-list">
            {activities.map((activity) => (
              <article
                className="admin-activity-item"
                key={activity.id}
              >
                <div
                  className={`admin-activity-icon ${
                    activity.actionType === "ROLE_CHANGED"
                      ? "role-activity"
                      : "status-activity"
                  }`}
                >
                  {activity.actionType === "ROLE_CHANGED" ? (
                    <ShieldCheck size={19} />
                  ) : (
                    <UserCheck size={19} />
                  )}
                </div>

                <div className="admin-activity-content">
                  <strong>{getActivityDescription(activity)}</strong>

                  <p>
                    Target: {activity.targetUserEmail || "Unknown user"}
                    {activity.targetUserId
                      ? ` (ID: ${activity.targetUserId})`
                      : ""}
                  </p>

                  <span>
                    Administrator: {activity.actorEmail || "Unknown"}
                  </span>
                </div>

                <div className="admin-activity-time">
                  <Clock size={13} />
                  <span>{formatDate(activity.createdAt)}</span>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}

export default AdminDashboard;
