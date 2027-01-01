import { useCallback, useEffect, useMemo, useState } from "react";
import {
  TrendingUp,
  TrendingDown,
  CalendarDays,
  Users,
  Award,
  RefreshCw,
} from "lucide-react";

import { getRegistrationTrends } from "../services/dashboardService";
import "./UserGrowthInsights.css";

const formatDate = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
};

function UserGrowthInsights() {
  const [trends, setTrends] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchInsights = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const endDate = new Date();
      const startDate = new Date();
      startDate.setDate(startDate.getDate() - 364);

      const data = await getRegistrationTrends(
        formatDate(startDate),
        formatDate(endDate)
      );

      setTrends(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error("User growth insights error:", err);
      setError(
        err.response?.data?.message ||
          "Unable to load user growth insights."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const loadInsights = async () => {
      try {
        const endDate = new Date();
        const startDate = new Date();
        startDate.setDate(startDate.getDate() - 364);

        const data = await getRegistrationTrends(
          formatDate(startDate),
          formatDate(endDate)
        );

        if (active) {
          setTrends(Array.isArray(data) ? data : []);
          setError("");
        }
      } catch (err) {
        if (!active) return;

        console.error("User growth insights error:", err);
        setError(
          err.response?.data?.message ||
            "Unable to load user growth insights."
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadInsights();

    const intervalId = window.setInterval(loadInsights, 60000);

    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, []);

  useEffect(() => {
    let active = true;

    const loadInsights = async () => {
      try {
        const endDate = new Date();
        const startDate = new Date();
        startDate.setDate(startDate.getDate() - 364);

        const data = await getRegistrationTrends(
          formatDate(startDate),
          formatDate(endDate)
        );

        if (active) {
          setTrends(Array.isArray(data) ? data : []);
          setError("");
        }
      } catch (err) {
        if (!active) return;

        console.error("User growth insights error:", err);
        setError(
          err.response?.data?.message ||
            "Unable to load user growth insights."
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadInsights();

    const intervalId = window.setInterval(loadInsights, 60000);

    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, []);

  const insights = useMemo(() => {
    const monthlyTotals = {};

    trends.forEach((item) => {
      if (!item.date) return;

      const month = item.date.slice(0, 7);

      monthlyTotals[month] =
        (monthlyTotals[month] || 0) +
        Number(item.registrations || 0);
    });

    const months = Object.keys(monthlyTotals).sort();

    const currentMonth = formatDate(new Date()).slice(0, 7);

    const previousDate = new Date();
    previousDate.setDate(1);
    previousDate.setMonth(previousDate.getMonth() - 1);

    const previousMonth = formatDate(previousDate).slice(0, 7);

    const currentRegistrations = monthlyTotals[currentMonth] || 0;
    const previousRegistrations = monthlyTotals[previousMonth] || 0;

    const hasPreviousMonthData = previousRegistrations > 0;

    const growthPercentage = hasPreviousMonthData
      ? ((currentRegistrations - previousRegistrations) /
          previousRegistrations) *
        100
      : null;

    const totalRegistrations = trends.reduce(
      (total, item) =>
        total + Number(item.registrations || 0),
      0
    );

    const averageDaily =
      trends.length > 0
        ? totalRegistrations / trends.length
        : 0;

    const highestMonth = months.reduce(
      (highest, month) => {
        if (
          !highest ||
          monthlyTotals[month] > highest.registrations
        ) {
          return {
            month,
            registrations: monthlyTotals[month],
          };
        }

        return highest;
      },
      null
    );

    return {
      currentRegistrations,
      previousRegistrations,
      growthPercentage,
      totalRegistrations,
      averageDaily,
      highestMonth,
    };
  }, [trends]);

  const formatMonth = (month) => {
    if (!month) return "No data";

    const [year, monthNumber] = month.split("-");

    return new Date(
      Number(year),
      Number(monthNumber) - 1,
      1
    ).toLocaleDateString("en-IN", {
      month: "long",
      year: "numeric",
    });
  };

  const growthValue =
    insights.growthPercentage === null
      ? "New"
      : `${insights.growthPercentage >= 0 ? "+" : ""}${insights.growthPercentage.toFixed(1)}%`;

  const growthDescription =
    insights.growthPercentage === null
      ? "No registrations in previous month"
      : `Previous month: ${insights.previousRegistrations}`;

  const GrowthIcon =
    insights.growthPercentage === null ||
    insights.growthPercentage >= 0
      ? TrendingUp
      : TrendingDown;

  const cards = [
    {
      title: "This Month",
      value: insights.currentRegistrations,
      description: "New registrations this month",
      icon: Users,
      type: "current",
    },
    {
      title: "Monthly Growth",
      value: growthValue,
      description: growthDescription,
      icon: GrowthIcon,
      type: "growth",
    },
    {
      title: "Daily Average",
      value: insights.averageDaily.toFixed(2),
      description: "Registrations per day (365-day period)",
      icon: CalendarDays,
      type: "average",
    },
    {
      title: "Best Month",
      value: insights.highestMonth?.registrations || 0,
      description: insights.highestMonth
        ? formatMonth(insights.highestMonth.month)
        : "No registration data",
      icon: Award,
      type: "best",
    },
  ];

  return (
    <section className="user-growth-insights">
      <div className="user-growth-header">
        <div>
          <h2>User Growth Insights</h2>
          <p>Monthly registration performance and growth metrics.</p>
        </div>

        <button
          type="button"
          onClick={fetchInsights}
          disabled={loading}
          aria-label="Refresh user growth insights"
        >
          <RefreshCw
            size={16}
            className={loading ? "growth-refresh-spinning" : ""}
          />
          Refresh
        </button>
      </div>

      {error ? (
        <div className="user-growth-message error" role="alert">
          {error}
        </div>
      ) : (
        <>
          <div className="user-growth-cards">
            {cards.map((card) => {
              const Icon = card.icon;

              return (
                <article
                  className={`user-growth-card ${card.type}`}
                  key={card.title}
                >
                  <div className="user-growth-card-icon">
                    <Icon size={21} />
                  </div>

                  <span>{card.title}</span>

                  <strong>
                    {loading ? "..." : card.value}
                  </strong>

                  <small>{card.description}</small>
                </article>
              );
            })}
          </div>

          <div className="user-growth-total">
            <span>Registrations during the last 365 days</span>
            <strong>
              {loading
                ? "..."
                : insights.totalRegistrations.toLocaleString("en-IN")}
            </strong>
          </div>
        </>
      )}
    </section>
  );
}

export default UserGrowthInsights;
