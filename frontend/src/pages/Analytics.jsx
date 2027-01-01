
import { useCallback, useEffect, useState } from "react";

import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from "recharts";

import {
  Users,
  ChartNoAxesCombined,
  TrendingUp,
  Eye,
  Heart,
  MessageCircle,
  Share2,
  FileSpreadsheet,
  RefreshCw,
} from "lucide-react";

import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { logoutUser } from "../services/authService";

import {
  getAnalyticsDashboard,
  getAnalyticsSummary,
  getPlatformComparison,
  getAccountAnalyticsHistory,
  exportAnalytics,
} from "../services/analyticsService";

import "./Analytics.css";

function Analytics() {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();

  const [dashboard, setDashboard] = useState(null);
  const [summary, setSummary] = useState(null);
  const [platforms, setPlatforms] = useState([]);
  const [growthHistory, setGrowthHistory] = useState([]);
  const [growthRange, setGrowthRange] = useState(30);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [exporting, setExporting] = useState("");

  const loadAnalytics = useCallback(
    async (showLoading = true, isActive = () => true) => {
      try {
        if (showLoading) {
          setLoading(true);
          setError("");
        }

        const [
          dashboardData,
          summaryData,
          platformData,
        ] = await Promise.all([
          getAnalyticsDashboard(),
          getAnalyticsSummary(),
          getPlatformComparison(),
        ]);

        if (!isActive()) {
          return;
        }

        setDashboard(dashboardData);
        setSummary(summaryData);

        setPlatforms(
          Array.isArray(platformData) ? platformData : []
        );

        const accountPerformances =
          dashboardData.accountPerformances || [];

        const historyResults = await Promise.allSettled(
          accountPerformances.map(async (account) => {
            const history = await getAccountAnalyticsHistory(
              account.socialAccountId
            );

            return {
              accountId: account.socialAccountId,
              platform: account.platform,
              history: Array.isArray(history) ? history : [],
            };
          })
        );

        if (!isActive()) {
          return;
        }

        const combinedHistory = historyResults
          .filter((result) => result.status === "fulfilled")
          .flatMap((result) =>
            result.value.history.map((snapshot) => ({
              ...snapshot,
              accountId: result.value.accountId,
              platform: result.value.platform,
            }))
          );

        setGrowthHistory(combinedHistory);

        const failedHistories = historyResults.filter(
          (result) => result.status === "rejected"
        );

        if (failedHistories.length > 0) {
          console.error(
            "Some account histories could not be loaded:",
            failedHistories
          );
        }
      } catch (err) {
        console.error("Analytics loading error:", err);

        if (!isActive()) {
          return;
        }

        if (
          err.response?.status === 401 ||
          err.response?.status === 403
        ) {
          logoutUser();
          navigate("/", { replace: true });
          return;
        }

        setError(
          err.response?.data?.message ||
            t("analyticsLoadError")
        );
      } finally {
        if (isActive()) {
          setLoading(false);
        }
      }
    },
    [navigate, t]
  );

  useEffect(() => {
    let active = true;

    Promise.resolve().then(() => {
      if (active) {
        loadAnalytics(false, () => active);
      }
    });

    return () => {
      active = false;
    };
  }, [loadAnalytics]);

  const handleExport = async (format) => {
    try {
      setExporting(format);

      const blob = await exportAnalytics(format);

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;

      link.download = `growfollowers-analytics.${
        format === "excel" ? "xlsx" : format
      }`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(url);
    } catch (err) {
      console.error("Export error:", err);

      setError(
        t("analyticsExportError", {
          format: format.toUpperCase(),
        })
      );
    } finally {
      setExporting("");
    }
  };

  const locale =
    i18n.language === "hi"
      ? "hi-IN"
      : i18n.language === "bn"
        ? "bn-IN"
        : "en-IN";

  const formatNumber = (value) =>
    value == null
      ? "N/A"
      : Number(value).toLocaleString(locale);

  const cutoffDate = new Date();
  cutoffDate.setDate(cutoffDate.getDate() - growthRange);

  const chartAccounts = [
    ...new Map(
      growthHistory.map((snapshot) => [
        snapshot.accountId,
        {
          accountId: snapshot.accountId,
          platform: snapshot.platform,
        },
      ])
    ).values(),
  ];

  const chartColors = [
    "#8b5cf6",
    "#06b6d4",
    "#f59e0b",
    "#22c55e",
    "#ec4899",
    "#3b82f6",
  ];

  const chartSnapshots = growthHistory
    .filter(
      (snapshot) =>
        snapshot.recordedAt &&
        snapshot.followers != null &&
        new Date(snapshot.recordedAt) >= cutoffDate
    )
    .sort(
      (a, b) =>
        new Date(a.recordedAt) -
        new Date(b.recordedAt)
    );

  const chartTimestamps = [
    ...new Set(
      chartSnapshots.map((snapshot) =>
        new Date(snapshot.recordedAt).getTime()
      )
    ),
  ].sort((a, b) => a - b);

  const chartData = chartTimestamps.map((timestamp) => {
    const matchingSnapshots = chartSnapshots.filter(
      (snapshot) =>
        new Date(snapshot.recordedAt).getTime() === timestamp
    );

    const row = {
      timestamp,
      date: new Date(timestamp).toLocaleString(locale, {
        day: "2-digit",
        month: "short",
        hour: "2-digit",
        minute: "2-digit",
      }),
    };

    matchingSnapshots.forEach((snapshot) => {
      row[`account_${snapshot.accountId}`] =
        snapshot.followers;
    });

    return row;
  });

  const stats = [
    {
      label: "totalFollowers",
      value: summary?.totalFollowers,
      icon: Users,
      color: "blue",
    },
    {
      label: "totalFollowing",
      value: summary?.totalFollowing,
      icon: TrendingUp,
      color: "purple",
    },
    {
      label: "totalPosts",
      value: summary?.totalPosts,
      icon: FileSpreadsheet,
      color: "orange",
    },
    {
      label: "totalLikes",
      value: summary?.totalLikes,
      icon: Heart,
      color: "pink",
    },
    {
      label: "totalViews",
      value: summary?.totalViews,
      icon: Eye,
      color: "green",
    },
    {
      label: "totalComments",
      value: summary?.totalComments,
      icon: MessageCircle,
      color: "yellow",
    },
    {
      label: "totalShares",
      value: summary?.totalShares,
      icon: Share2,
      color: "cyan",
    },
    {
      label: "savedSnapshots",
      value: summary?.totalSnapshots,
      icon: ChartNoAxesCombined,
      color: "indigo",
    },
  ];

  if (loading) {
    return (
      <div className="analytics-loading">
        <RefreshCw className="loading-icon" size={28} />
        <p>{t("loadingAnalytics")}</p>
      </div>
    );
  }

  return (
    <main className="analytics-main">
      <header className="analytics-header">
        <div>
          <h1>{t("analytics")}</h1>
          <p>{t("analyticsDescription")}</p>
        </div>

        <button
          className="refresh-button"
          onClick={() => loadAnalytics()}
          disabled={loading}
          type="button"
        >
          <RefreshCw size={17} />
          {t("refresh")}
        </button>
      </header>

      {error && (
        <div className="analytics-error" role="alert">
          {error}
        </div>
      )}

      <section className="analytics-overview">
        <div className="section-heading">
          <div>
            <h2>{t("performanceOverview")}</h2>
            <p>{t("combinedStatistics")}</p>
          </div>
        </div>

        <div className="analytics-stats-grid">
          {stats.map((stat) => {
            const Icon = stat.icon;

            return (
              <div
                className="analytics-stat-card"
                key={stat.label}
              >
                <div className={`stat-icon ${stat.color}`}>
                  <Icon size={21} />
                </div>

                <div>
                  <p>{t(stat.label)}</p>
                  <h3>{formatNumber(stat.value)}</h3>
                </div>
              </div>
            );
          })}
        </div>
      </section>

      <section className="analytics-section">
        <div className="section-heading">
          <div>
            <h2>{t("followerGrowth")}</h2>
            <p>{t("followerGrowthDescription")}</p>
          </div>

          <div className="growth-range-buttons">
            {[7, 30, 90].map((days) => (
              <button
                key={days}
                type="button"
                className={
                  growthRange === days ? "active" : ""
                }
                onClick={() => setGrowthRange(days)}
              >
                {days}{t("daysShort")}
              </button>
            ))}
          </div>
        </div>

        <div className="growth-chart-card">
          {chartData.length > 0 ? (
            <ResponsiveContainer width="100%" height="100%">
              <LineChart
                data={chartData}
                margin={{
                  top: 15,
                  right: 20,
                  left: 5,
                  bottom: 5,
                }}
              >
                <CartesianGrid
                  stroke="#272a36"
                  strokeDasharray="4 4"
                  vertical={false}
                />

                <XAxis
                  dataKey="date"
                  stroke="#9ca3af"
                  tick={{
                    fill: "#9ca3af",
                    fontSize: 12,
                  }}
                />

                <YAxis
                  stroke="#9ca3af"
                  tick={{
                    fill: "#9ca3af",
                    fontSize: 12,
                  }}
                  width={65}
                />

                <Tooltip
                  contentStyle={{
                    background: "#151720",
                    border: "1px solid #49316e",
                    borderRadius: "10px",
                    color: "#f8fafc",
                  }}
                  formatter={(value, name) => [
                    formatNumber(value),
                    name,
                  ]}
                />

                <Legend />

                {chartAccounts.map((account, index) => (
                  <Line
                    key={account.accountId}
                    type="monotone"
                    dataKey={`account_${account.accountId}`}
                    name={`${account.platform} (#${account.accountId})`}
                    stroke={
                      chartColors[index % chartColors.length]
                    }
                    strokeWidth={3}
                    connectNulls
                    dot={{
                      r: 4,
                      strokeWidth: 2,
                    }}
                    activeDot={{ r: 7 }}
                  />

                ))}
              </LineChart>
            </ResponsiveContainer>
          ) : (
            <div className="analytics-empty">
              {t("noFollowerHistory")}
            </div>
          )}
        </div>
      </section>

      <section className="analytics-section">
        <div className="section-heading">
          <div>
            <h2>{t("platformPerformance")}</h2>
            <p>{t("platformPerformanceDescription")}</p>
          </div>
        </div>

        {platforms.length === 0 ? (
          <div className="analytics-empty">
            {t("noPlatformAnalytics")}
          </div>
        ) : (
          <div className="platform-table-wrapper">
            <table className="platform-table">
              <thead>
                <tr>
                  <th>{t("platform")}</th>
                  <th>{t("followers")}</th>
                  <th>{t("following")}</th>
                  <th>{t("posts")}</th>
                  <th>{t("likes")}</th>
                  <th>{t("views")}</th>
                </tr>
              </thead>

              <tbody>
                {platforms.map((platform, index) => (
                  <tr
                    key={`${platform.platform}-${index}`}
                  >
                    <td>
                      <strong>{platform.platform}</strong>
                    </td>
                    <td>{formatNumber(platform.followers)}</td>
                    <td>{formatNumber(platform.following)}</td>
                    <td>{formatNumber(platform.totalPosts)}</td>
                    <td>{formatNumber(platform.totalLikes)}</td>
                    <td>{formatNumber(platform.totalViews)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="analytics-section">
        <div className="section-heading">
          <div>
            <h2>{t("accountPerformance")}</h2>
            <p>{t("accountPerformanceDescription")}</p>
          </div>
        </div>

        {!dashboard?.accountPerformances?.length ? (
          <div className="analytics-empty">
            {t("noAccountPerformance")}
          </div>
        ) : (
          <div className="platform-table-wrapper">
            <table className="platform-table">
              <thead>
                <tr>
                  <th>{t("accountId")}</th>
                  <th>{t("platform")}</th>
                  <th>{t("followers")}</th>
                  <th>{t("likes")}</th>
                  <th>{t("views")}</th>
                  <th>{t("lastUpdated")}</th>
                </tr>
              </thead>

              <tbody>
                {dashboard.accountPerformances.map(
                  (account, index) => (
                    <tr
                      key={`${account.socialAccountId}-${index}`}
                    >
                      <td>#{account.socialAccountId}</td>

                      <td>
                        <strong>{account.platform}</strong>
                      </td>

                      <td>{formatNumber(account.followers)}</td>
                      <td>{formatNumber(account.totalLikes)}</td>
                      <td>{formatNumber(account.totalViews)}</td>

                      <td>
                        {account.recordedAt
                          ? new Date(
                              account.recordedAt
                            ).toLocaleString(locale)
                          : "N/A"}
                      </td>
                    </tr>
                  )
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="analytics-section export-section">
        <div>
          <h2>{t("exportAnalyticsReport")}</h2>
          <p>{t("exportAnalyticsDescription")}</p>
        </div>

        <div className="export-buttons">
          <button
            type="button"
            onClick={() => handleExport("csv")}
            disabled={!!exporting}
          >
            {exporting === "csv"
              ? t("exporting")
              : t("downloadCsv")}
          </button>

          <button
            type="button"
            onClick={() => handleExport("excel")}
            disabled={!!exporting}
          >
            {exporting === "excel"
              ? t("exporting")
              : t("downloadExcel")}
          </button>

          <button
            type="button"
            onClick={() => handleExport("pdf")}
            disabled={!!exporting}
          >
            {exporting === "pdf"
              ? t("exporting")
              : t("downloadPdf")}
          </button>
        </div>
      </section>
    </main>
  );
}

export default Analytics;
