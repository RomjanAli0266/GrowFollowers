
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";
import {
  Users,
  UserPlus,
  TrendingUp,
} from "lucide-react";

import { logoutUser } from "../services/authService";
import { getSocialAccounts } from "../services/socialAccountService";
import {
  getAnalyticsDashboard,
  getAccountAnalyticsHistory,
} from "../services/analyticsService";

import "./Audience.css";

function Audience() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  const [totalAudience, setTotalAudience] = useState(null);
  const [newFollowers, setNewFollowers] = useState(null);
  const [audienceGrowth, setAudienceGrowth] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchAudienceData = async () => {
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
          setError("Unable to load audience analytics.");
          return;
        }

        const analytics = analyticsResult.value;
        const followers = analytics?.totalFollowers;

        setTotalAudience(
          typeof followers === "number" &&
            Number.isFinite(followers)
            ? followers
            : null
        );

        if (accountsResult.status === "rejected") {
          console.error(
            "Social accounts error:",
            accountsResult.reason
          );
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
          return;
        }

        const historyResults = await Promise.allSettled(
          connectedAccounts.map((account) =>
            getAccountAnalyticsHistory(account.id)
          )
        );

        let previousTotal = 0;
        let currentTotal = 0;
        let allHistoriesValid = true;

        for (const result of historyResults) {
          if (result.status !== "fulfilled") {
            allHistoriesValid = false;
            console.error("Audience history error:", result.reason);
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

          setNewFollowers(increase);
          setAudienceGrowth(percentage);
        }
      } catch (fetchError) {
        console.error("Audience page error:", fetchError);
        setError("Unable to load audience data.");
      } finally {
        setIsLoading(false);
      }
    };

    fetchAudienceData();
  }, [navigate]);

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

          <section className="audience-content">
            <h2>{t("audienceOverview")}</h2>

            <p>
              {t("audienceInsights")}
            </p>

            <p className="audience-demo">
              Detailed audience demographics and insights are not
              currently available from the connected social account APIs.
              The figures above are calculated from stored follower
              analytics snapshots.
            </p>
          </section>
        </>
      )}
    </div>
  );
}

export default Audience;
