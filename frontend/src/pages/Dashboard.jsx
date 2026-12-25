
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { getUserProfile } from "../services/userService";
import { logoutUser } from "../services/authService";
import { getSocialAccounts } from "../services/socialAccountService";
import {
  getAnalyticsDashboard,
  getAccountAnalyticsHistory,
} from "../services/analyticsService";

import "./Dashboard.css";

function Dashboard() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  const [user, setUser] = useState(null);
  const [connectedAccounts, setConnectedAccounts] = useState(null);
  const [totalFollowers, setTotalFollowers] = useState(null);
  const [followerGrowth, setFollowerGrowth] = useState(null);

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        const results = await Promise.allSettled([
          getUserProfile(),
          getSocialAccounts(),
          getAnalyticsDashboard(),
        ]);

        const profileResult = results[0];

        if (profileResult.status === "rejected") {
          const profileError = profileResult.reason;

          console.error("Profile error:", profileError);

          if (
            profileError.response?.status === 401 ||
            profileError.response?.status === 403
          ) {
            logoutUser();
            navigate("/", { replace: true });
            return;
          }

          setError(t("profileLoadError"));
          return;
        }

        setUser(profileResult.value);

        const accountsResult = results[1];
        let connected = [];

        if (accountsResult.status === "fulfilled") {
          const accounts = Array.isArray(accountsResult.value)
            ? accountsResult.value
            : [];

          connected = accounts.filter(
            (account) =>
              String(account.status).toUpperCase() === "CONNECTED"
          );

          setConnectedAccounts(connected.length);
        } else {
          console.error(
            "Social accounts error:",
            accountsResult.reason
          );
        }

        const analyticsResult = results[2];

        if (analyticsResult.status === "fulfilled") {
          const analytics = analyticsResult.value;
          const followers = analytics?.totalFollowers;

          setTotalFollowers(
            typeof followers === "number" &&
              Number.isFinite(followers)
              ? followers
              : null
          );
        } else {
          console.error(
            "Analytics dashboard error:",
            analyticsResult.reason
          );
        }

        // Calculate combined follower growth across connected accounts.
        if (accountsResult.status === "fulfilled" && connected.length > 0) {
          const historyResults = await Promise.allSettled(
            connected.map((account) =>
              getAccountAnalyticsHistory(account.id)
            )
          );

          let previousTotal = 0;
          let currentTotal = 0;
          let allHistoriesValid = true;

          for (const result of historyResults) {
            if (result.status !== "fulfilled") {
              allHistoriesValid = false;
              console.error(
                "Account history error:",
                result.reason
              );
              break;
            }

            const history = Array.isArray(result.value)
              ? result.value
              : [];

            const validSnapshots = history
              .filter(
                (snapshot) =>
                  typeof snapshot.followers === "number" &&
                  Number.isFinite(snapshot.followers) &&
                  snapshot.recordedAt
              )
              .sort(
                (a, b) =>
                  new Date(a.recordedAt).getTime() -
                  new Date(b.recordedAt).getTime()
              );

            if (validSnapshots.length < 2) {
              allHistoriesValid = false;
              break;
            }

            const previousSnapshot =
              validSnapshots[validSnapshots.length - 2];

            const latestSnapshot =
              validSnapshots[validSnapshots.length - 1];

            previousTotal += previousSnapshot.followers;
            currentTotal += latestSnapshot.followers;
          }

          if (allHistoriesValid) {
            const increase = currentTotal - previousTotal;

            const percentage =
              previousTotal > 0
                ? (increase / previousTotal) * 100
                : null;

            setFollowerGrowth({
              increase,
              percentage,
            });
          }
        }
      } catch (error) {
        console.error("Dashboard error:", error);
        setError(t("profileLoadError"));
      } finally {
        setIsLoading(false);
      }
    };

    fetchDashboardData();
  }, [navigate, t]);

  const formatNumber = (value) => {
    if (value === null || value === undefined) {
      return "N/A";
    }

    return value.toLocaleString();
  };

  const formatGrowth = () => {
    if (!followerGrowth) {
      return "N/A";
    }

    const { increase, percentage } = followerGrowth;

    const formattedIncrease =
      increase > 0 ? `+${formatNumber(increase)}` : formatNumber(increase);

    if (percentage === null) {
      return formattedIncrease;
    }

    return `${formattedIncrease} (${percentage >= 0 ? "+" : ""}${percentage.toFixed(2)}%)`;
  };

  return (
    <main className="dashboard-main">
      <header className="dashboard-header">
        <div>
          <h1>{t("dashboard")}</h1>
          <p>{t("welcomeMessage")}</p>
        </div>
      </header>

      {isLoading ? (
        <p>{t("loadingProfile")}</p>
      ) : error ? (
        <p role="alert">{error}</p>
      ) : (
        <>
          <section className="dashboard-welcome">
            <h2>
              {t("welcome")}, {user?.fullName}!
            </h2>

            <p>{t("dashboardDescription")}</p>

            <p>
              {t("email")}: {user?.email}
            </p>
          </section>

          <section className="dashboard-stats">
            <div className="stat-card">
              <span>{t("connectedAccounts")}</span>
              <h2>{formatNumber(connectedAccounts)}</h2>
              <p>{t("connectedAccountsDescription")}</p>
            </div>

            <div className="stat-card">
              <span>{t("totalFollowers")}</span>
              <h2>{formatNumber(totalFollowers)}</h2>
              <p>{t("followersDescription")}</p>
            </div>

            <div className="stat-card">
              <span>{t("followerGrowth")}</span>
              <h2>{formatGrowth()}</h2>
              <p>{t("growthDescription")}</p>
            </div>
          </section>
        </>
      )}
    </main>
  );
}

export default Dashboard;
