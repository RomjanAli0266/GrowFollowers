import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";
import {
  Users,
  UserPlus,
  TrendingUp,
  Heart,
  Activity,
  Eye,
} from "lucide-react";

import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
} from "recharts";

import { logoutUser } from "../services/authService";
import { getSocialAccounts } from "../services/socialAccountService";
import {
  getAnalyticsDashboard,
  getPeriodGrowth,
  getAnalyticsTrends,
} from "../services/analyticsService";

import "./Audience.css";

// Fetch every page of trend history for one account.
const getAllAccountTrends = async (
  accountId,
  startDateTime,
  endDateTime
) => {
  const pageSize = 100;
  let page = 0;
  let totalPages = 1;
  const allSnapshots = [];

  while (page < totalPages) {
    const response = await getAnalyticsTrends(
      accountId,
      startDateTime,
      endDateTime,
      page,
      pageSize
    );

    const content = Array.isArray(response?.content)
      ? response.content
      : [];

    allSnapshots.push(...content);

    totalPages = Number.isFinite(response?.totalPages)
      ? response.totalPages
      : 1;

    page += 1;
  }

  return allSnapshots;
};

function CustomAudienceTooltip({ active, payload, label }) {
  if (!active || !payload || payload.length === 0) {
    return null;
  }

  const point = payload.find(
    (item) => item.dataKey === "followers"
  )?.payload ?? payload[0].payload;

  return (
    <div className="audience-custom-tooltip">
      <p>Date: {label}</p>

      <p>
        Current Period: {Number(point.followers).toLocaleString()} followers
      </p>

      {point.change !== null && (
        <p
          className={
            point.change > 0
              ? "tooltip-growth-positive"
              : point.change < 0
                ? "tooltip-growth-negative"
                : "tooltip-growth-neutral"
          }
        >
          Change: {point.change > 0 ? "+" : ""}
          {point.change.toLocaleString()}
        </p>
      )}

      {point.previousFollowers !== null && (
        <p className="tooltip-previous">
          Previous Period:{" "}
          {Number(point.previousFollowers).toLocaleString()}
        </p>
      )}
    </div>
  );
}
function Audience() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  const [totalAudience, setTotalAudience] = useState(null);
  const [newFollowers, setNewFollowers] = useState(null);
  const [audienceGrowth, setAudienceGrowth] = useState(null);
  const [engagementStats, setEngagementStats] = useState({
    likes: null,
    engagements: null,
    views: null,
    engagementRate: null,
  });
  const [selectedPeriod, setSelectedPeriod] = useState(() => {
    const savedPeriod = Number(localStorage.getItem("audienceReportingPeriod"));
    return [7, 30, 90].includes(savedPeriod) ? savedPeriod : 30;
  });

  const [chartData, setChartData] = useState([]);
  const [previousChartData, setPreviousChartData] = useState([]);
  const [previousChartWarning, setPreviousChartWarning] = useState("");
  const [chartLoading, setChartLoading] = useState(true);
  const [chartError, setChartError] = useState("");

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  // Save the selected reporting period across page refreshes.
  useEffect(() => {
    localStorage.setItem(
      "audienceReportingPeriod",
      String(selectedPeriod)
    );
  }, [selectedPeriod]);

  useEffect(() => {
    let cancelled = false;

    const fetchAudienceData = async () => {
      setIsLoading(true);
      setChartLoading(true);
      setError("");
      setChartError("");
      setChartData([]);
      setPreviousChartWarning("");

      try {
        const [accountsResult, analyticsResult] =
          await Promise.allSettled([
            getSocialAccounts(),
            getAnalyticsDashboard(),
          ]);

        if (analyticsResult.status === "rejected") {
          const analyticsError = analyticsResult.reason;

          if (
            analyticsError.response?.status === 401 ||
            analyticsError.response?.status === 403
          ) {
            logoutUser();
            navigate("/", { replace: true });
            return;
          }

          console.error("Audience analytics error:", analyticsError);

          if (!cancelled) {
            setError("Unable to load audience analytics.");
          }
          return;
        }

        const analytics = analyticsResult.value;
        const followers = analytics?.totalFollowers;

        if (!cancelled) {
          setTotalAudience(
            typeof followers === "number" &&
              Number.isFinite(followers)
              ? followers
              : null
          );
        }

        if (accountsResult.status === "rejected") {
          console.error(
            "Social accounts error:",
            accountsResult.reason
          );

          if (!cancelled) {
            setChartError("Unable to load connected social accounts.");
            setChartLoading(false);
          }
          return;
        }

        const accounts = Array.isArray(accountsResult.value)
          ? accountsResult.value
          : [];

        const connectedAccounts = accounts.filter(
          (account) =>
            String(account.status).toUpperCase() === "CONNECTED"
        );

        if (connectedAccounts.length === 0) {
          if (!cancelled) {
            setNewFollowers(0);
            setAudienceGrowth(null);
            setChartData([]);
            setChartLoading(false);
          }
          return;
        }

        const endDate = new Date();
        const startDate = new Date(endDate);
        startDate.setDate(startDate.getDate() - selectedPeriod);

        const toLocalDateTime = (date) => {
          const offset = date.getTimezoneOffset() * 60000;

          return new Date(date.getTime() - offset)
            .toISOString()
            .slice(0, 19);
        };

        const startDateTime = toLocalDateTime(startDate);
        const endDateTime = toLocalDateTime(endDate);

        // Calculate the previous reporting period.
        const previousEndDate = new Date(startDate);
        const previousStartDate = new Date(previousEndDate);

        previousStartDate.setDate(
          previousStartDate.getDate() - selectedPeriod
        );

        const previousStartDateTime =
          toLocalDateTime(previousStartDate);

        const previousEndDateTime =
          toLocalDateTime(previousEndDate);

        // Load period growth for the existing audience cards.
        const growthResults = await Promise.allSettled(
          connectedAccounts.map((account) =>
            getPeriodGrowth(
              account.id,
              startDateTime,
              endDateTime
            )
          )
        );

        let totalIncrease = 0;
        let totalStartingFollowers = 0;
        let allGrowthResultsValid = true;

        for (const result of growthResults) {
          if (result.status !== "fulfilled") {
            allGrowthResultsValid = false;
            console.error(
              "Audience period growth unavailable:",
              result.reason
            );
            break;
          }

          const growth = result.value;

          if (
            typeof growth?.startingFollowers !== "number" ||
            typeof growth?.endingFollowers !== "number" ||
            typeof growth?.followerIncrease !== "number"
          ) {
            allGrowthResultsValid = false;
            break;
          }

          totalStartingFollowers += growth.startingFollowers;
          totalIncrease += growth.followerIncrease;
        }

        if (!cancelled && allGrowthResultsValid) {
          const percentage =
            totalStartingFollowers > 0
              ? (totalIncrease / totalStartingFollowers) * 100
              : null;

          setNewFollowers(totalIncrease);
          setAudienceGrowth(percentage);
        }

        // Load actual analytics snapshots for the chart.
        const trendResults = await Promise.allSettled(
          connectedAccounts.map((account) =>
            getAllAccountTrends(
              account.id,
              startDateTime,
              endDateTime
            )
          )
        );

    const latestSnapshots = trendResults.flatMap((result) => {
      if (result.status !== "fulfilled" || !result.value?.length) {
        return [];
      }

      const latestSnapshot = [...result.value].sort(
        (a, b) => new Date(b.recordedAt) - new Date(a.recordedAt)
      )[0];

      return latestSnapshot ? [latestSnapshot] : [];
    });

    if (latestSnapshots.length > 0) {
      const validReachSnapshots = latestSnapshots.filter(
        (snapshot) =>
          snapshot.totalReach != null &&
          snapshot.totalEngagements != null &&
          Number(snapshot.totalReach) > 0 &&
          Number(snapshot.totalEngagements) >= 0
      );

      const totalReach = validReachSnapshots.reduce(
        (sum, snapshot) => sum + Number(snapshot.totalReach),
        0
      );

      const totalInteractions = validReachSnapshots.reduce(
        (sum, snapshot) => sum + Number(snapshot.totalEngagements),
        0
      );

      setEngagementStats({
        likes: latestSnapshots.reduce(
          (sum, snapshot) => sum + (Number(snapshot.totalLikes) || 0),
          0
        ),
        engagements: latestSnapshots.reduce(
          (sum, snapshot) => sum + (Number(snapshot.totalEngagements) || 0),
          0
        ),
        views: latestSnapshots.reduce(
          (sum, snapshot) => sum + (Number(snapshot.totalViews) || 0),
          0
        ),
        engagementRate:
          validReachSnapshots.length > 0 && totalReach > 0
            ? (totalInteractions / totalReach) * 100
            : null,
      });
    } else {
      setEngagementStats({
        likes: null,
        engagements: null,
        views: null,
        engagementRate: null,
      });
    }

    // Load snapshots from the previous reporting period.
    const previousTrendResults = await Promise.allSettled(
      connectedAccounts.map((account) =>
        getAllAccountTrends(
          account.id,
          previousStartDateTime,
          previousEndDateTime
        )
      )
    );

       const failedPreviousResults = previousTrendResults.filter(
         (result) => result.status === "rejected"
       );

       if (failedPreviousResults.length > 0 && !cancelled) {
         setPreviousChartWarning(
           "Previous-period comparison is incomplete because some historical data could not be loaded."
         );
       }

        const failedTrendResult = trendResults.find(
          (result) => result.status === "rejected"
        );

        if (failedTrendResult) {
          const trendError = failedTrendResult.reason;

          console.error("Audience trend error:", trendError);

          if (
            trendError.response?.status === 401 ||
            trendError.response?.status === 403
          ) {
            logoutUser();
            navigate("/", { replace: true });
            return;
          }

          if (!cancelled) {
            setChartError("Unable to load follower growth history.");
          }

          return;
        }

        // Keep only valid follower snapshots.
        // For multiple accounts, use the latest snapshot per account per day.
        const dailySnapshots = new Map();

        trendResults.forEach((result, accountIndex) => {
          const accountId = connectedAccounts[accountIndex].id;

          result.value.forEach((snapshot) => {
            if (
              snapshot?.recordedAt == null ||
              typeof snapshot.followers !== "number" ||
              !Number.isFinite(snapshot.followers)
            ) {
              return;
            }

            const dateKey = String(snapshot.recordedAt).slice(0, 10);

            if (!dailySnapshots.has(dateKey)) {
              dailySnapshots.set(dateKey, new Map());
            }

            const accountSnapshots = dailySnapshots.get(dateKey);
            const existing = accountSnapshots.get(accountId);

            if (
              !existing ||
              String(snapshot.recordedAt) >
                String(existing.recordedAt)
            ) {
              accountSnapshots.set(accountId, snapshot);
            }
          });
        });

        const formattedChartData = Array.from(dailySnapshots.entries())
          .sort(([dateA], [dateB]) => dateA.localeCompare(dateB))
          .map(([date, accountSnapshots]) => {
            const followers = Array.from(accountSnapshots.values()).reduce(
              (total, snapshot) => total + snapshot.followers,
              0
            );

            const parsedDate = new Date(`${date}T00:00:00`);

            return {
              date,
              label: parsedDate.toLocaleDateString("en-IN", {
                day: "numeric",
                month: "short",
              }),
              followers,
            };
          })
          .map((point, index, points) => ({
            ...point,
            change:
              index === 0
                ? null
                : point.followers - points[index - 1].followers,
          }));

      // Aggregate previous-period snapshots by date.
      const previousDailySnapshots = new Map();

      previousTrendResults.forEach((result, accountIndex) => {
        if (result.status !== "fulfilled") return;

        const accountId = connectedAccounts[accountIndex].id;

        result.value.forEach((snapshot) => {
          if (
            snapshot?.recordedAt == null ||
            typeof snapshot.followers !== "number" ||
            !Number.isFinite(snapshot.followers)
          ) {
            return;
          }

          const dateKey = String(snapshot.recordedAt).slice(0, 10);

          if (!previousDailySnapshots.has(dateKey)) {
            previousDailySnapshots.set(dateKey, new Map());
          }

          const accountSnapshots = previousDailySnapshots.get(dateKey);
          const existing = accountSnapshots.get(accountId);

          if (
            !existing ||
            String(snapshot.recordedAt) > String(existing.recordedAt)
          ) {
            accountSnapshots.set(accountId, snapshot);
          }
        });
      });

      const formattedPreviousChartData = Array.from(
        previousDailySnapshots.entries()
      )
        .sort(([dateA], [dateB]) => dateA.localeCompare(dateB))
        .map(([date, accountSnapshots]) => ({
          date,
          followers: Array.from(accountSnapshots.values()).reduce(
            (total, snapshot) => total + snapshot.followers,
            0
          ),
        }));

        if (!cancelled) {
          setChartData(formattedChartData);
          setPreviousChartData(formattedPreviousChartData);
        }
      } catch (fetchError) {
        console.error("Audience page error:", fetchError);

        if (!cancelled) {
          setError("Unable to load audience data.");
        }
      } finally {
        if (!cancelled) {
          setIsLoading(false);
          setChartLoading(false);
        }
      }
    };

    fetchAudienceData();

    return () => {
      cancelled = true;
    };
  }, [navigate, selectedPeriod]);

  const firstFollowers =
    chartData.length > 0
      ? chartData[0].followers
      : 0;

  const latestFollowers =
    chartData.length > 0
      ? chartData[chartData.length - 1].followers
      : 0;

  const overallGrowth = latestFollowers - firstFollowers;

  // Calculate reporting-period boundaries in component scope.
  const currentPeriodStart = new Date();
  currentPeriodStart.setDate(
    currentPeriodStart.getDate() - selectedPeriod
  );

  const previousPeriodStart = new Date(currentPeriodStart);
  previousPeriodStart.setDate(
    previousPeriodStart.getDate() - selectedPeriod
  );

  const getCalendarDayNumber = (dateValue) => {
    const [year, month, day] = String(dateValue)
      .slice(0, 10)
      .split("-")
      .map(Number);

    return Date.UTC(year, month - 1, day) / 86400000;
  };

  const getDateKey = (date) => {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
  };

  const previousFollowersByOffset = new Map();

  previousChartData.forEach((point) => {
    const offset =
      getCalendarDayNumber(point.date) -
      getCalendarDayNumber(getDateKey(previousPeriodStart));

    previousFollowersByOffset.set(offset, point.followers);
  });

  const currentPeriodStartDay =
    getCalendarDayNumber(getDateKey(currentPeriodStart));

  const comparisonChartData = chartData.map((point) => {
    const offset =
      getCalendarDayNumber(point.date) - currentPeriodStartDay;

    return {
      ...point,
      previousFollowers: previousFollowersByOffset.has(offset)
        ? previousFollowersByOffset.get(offset)
        : null,
    };
  });

  const hasPreviousPeriodData = comparisonChartData.some(
    (point) => point.previousFollowers !== null
  );


  const overallGrowthPercentage =
    firstFollowers > 0
      ? (overallGrowth / firstFollowers) * 100
      : 0;

  const growthTrend =
    overallGrowth > 0
      ? "Increasing"
      : overallGrowth < 0
        ? "Decreasing"
        : "Unchanged";

  const formatNumber = (value) => {
    if (value === null || value === undefined) {
      return "N/A";
    }

    return value.toLocaleString();
  };

  const formatGrowth = () => {
    if (audienceGrowth === null) {
      return "N/A";
    }

    return `${audienceGrowth >= 0 ? "+" : ""}${audienceGrowth.toFixed(2)}%`;
  };

  const audienceStats = [
    {
      title: t("totalAudience"),
      value: formatNumber(totalAudience),
      icon: Users,
    },
    {
      title: t("newFollowers"),
      value: formatNumber(newFollowers),
      icon: UserPlus,
    },
    {
      title: t("audienceGrowth"),
      value: formatGrowth(),
      icon: TrendingUp,
    },
  ];

  return (
    <div className="audience-page">
      <header className="audience-header">
        <div>
          <h1>{t("audience")}</h1>
          <p>{t("audienceDescription")}</p>
        </div>

        <div className="audience-period-selector">
          <label htmlFor="audience-period">Reporting Period</label>

          <select
            id="audience-period"
            value={selectedPeriod}
            onChange={(event) =>
              setSelectedPeriod(Number(event.target.value))
            }
          >
            <option value={7}>Last 7 Days</option>
            <option value={30}>Last 30 Days</option>
            <option value={90}>Last 90 Days</option>
          </select>
        </div>
      </header>

      {isLoading ? (
        <p>Loading audience analytics...</p>
      ) : error ? (
        <p role="alert">{error}</p>
      ) : (
        <>
          <section className="audience-stats">
            {audienceStats.map((stat) => {
              const Icon = stat.icon;

              return (
                <div className="audience-card" key={stat.title}>
                  <Icon size={24} />
                  <span>{stat.title}</span>
                  <h2>{stat.value}</h2>
                </div>
              );
            })}
                  </section>

                  {/* ENGAGEMENT INSIGHTS */}
                  <section className="audience-stats engagement-stats">
                    <div className="audience-card">
                      <Heart size={24} />
                      <span>Latest Likes</span>
                      <h2>{formatNumber(engagementStats.likes)}</h2>
                    </div>

                    <div className="audience-card">
                      <Activity size={24} />
                      <span>Engagements</span>
                      <h2>{formatNumber(engagementStats.engagements)}</h2>
                    </div>

                    <div className="audience-card">
                      <Eye size={24} />
                      <span>Latest Views</span>
                      <h2>{formatNumber(engagementStats.views)}</h2>
                    </div>

                    <div className="audience-card">
                      <TrendingUp size={24} />
                      <span>Engagement Rate</span>
                      <h2>
                        {engagementStats.engagementRate === null
                          ? "N/A"
                          : `${engagementStats.engagementRate.toFixed(2)}%`}
                      </h2>
                    </div>
                  </section>

                  <p className="engagement-note">
                    Latest available insights from your connected accounts. Values
                    reflect the platform's reported insights window, not necessarily
                    the selected reporting period.
                  </p>

                  <section className="audience-content">
                    <h2>Follower Growth Trend</h2>

            <div className={`audience-trend-indicator ${
              overallGrowth > 0
                ? "trend-positive"
                : overallGrowth < 0
                  ? "trend-negative"
                  : "trend-neutral"
            }`}>
              <span>
                {overallGrowth > 0
                  ? "Increasing"
                  : overallGrowth < 0
                    ? "Decreasing"
                    : "Unchanged"}
              </span>
              <strong>
                {overallGrowth > 0 ? "+" : ""}
                {overallGrowth.toLocaleString()} followers (
                {overallGrowthPercentage > 0 ? "+" : ""}
                {overallGrowthPercentage.toFixed(2)}%)
              </strong>
            </div>
            <p>
              Your recorded follower count over the last {selectedPeriod} days.
            </p>

            {previousChartWarning && (
              <p className="audience-warning" role="status">
                {previousChartWarning}
              </p>
            )}

            {chartLoading ? (
              <p>Loading follower history...</p>
            ) : chartError ? (
              <p role="alert">{chartError}</p>
            ) : chartData.length === 0 ? (
              <p className="audience-demo">
                No follower history is available for this period yet.
                New analytics snapshots will appear here as they are collected.
              </p>
            ) : (
              <div className="audience-chart">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart
                    data={comparisonChartData}
                    margin={{
                      top: 15,
                      right: 20,
                      left: 5,
                      bottom: 5,
                    }}
                  >
                    <CartesianGrid
                      stroke="#292d3a"
                      strokeDasharray="4 4"
                    />

                    <XAxis
                      dataKey="label"
                      stroke="#9298aa"
                      tick={{ fill: "#9298aa", fontSize: 12 }}
                      tickLine={false}
                      axisLine={false}
                      interval="preserveStartEnd"
                      minTickGap={25}
                    />

                    <YAxis
                      stroke="#9298aa"
                      tick={{ fill: "#9298aa", fontSize: 12 }}
                      tickLine={false}
                      axisLine={false}
                      tickFormatter={(value) =>
                        Number(value).toLocaleString()
                      }
                      domain={["dataMin - 5", "dataMax + 5"]}
                    />

                    <Tooltip content={<CustomAudienceTooltip />} />
                   <Legend
                     verticalAlign="top"
                     align="right"
                     wrapperStyle={{
                       color: "#e5e7eb",
                       fontSize: "12px",
                       paddingBottom: "10px",
                     }}
                     payload={[
                       {
                         value: "Current Period",
                         type: "line",
                         color: "#8b5cf6",
                       },
                       ...(hasPreviousPeriodData
                         ? [
                             {
                               value: "Previous Period",
                               type: "line",
                               color: "#f59e0b",
                             },
                           ]
                         : []),
                     ]}
                   />

                    <Line
                      type="monotone"
                      dataKey="followers"
                      name="Current Period"
                      stroke="#8b5cf6"
                      strokeWidth={3}
                      dot={{
                        r: 3,
                        fill: "#8b5cf6",
                        strokeWidth: 0,
                      }}
                      activeDot={{
                        r: 6,
                        fill: "#a78bfa",
                        stroke: "#ffffff",
                        strokeWidth: 2,
                      }}
                      connectNulls={false}
                    />

                    {hasPreviousPeriodData && (
                      <Line
                        type="monotone"
                        dataKey="previousFollowers"
                        name="Previous Period"
                        stroke="#f59e0b"
                        strokeWidth={2}
                        strokeDasharray="6 4"
                        dot={false}
                        activeDot={{
                          r: 5,
                          fill: "#f59e0b",
                          stroke: "#ffffff",
                          strokeWidth: 2,
                        }}
                        connectNulls={false}
                      />
                    )}
                  </LineChart>
                </ResponsiveContainer>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}

export default Audience;