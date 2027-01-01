
import { useCallback, useEffect, useState } from "react";
import {
  Target,
  RefreshCw,
  TrendingUp,
  Users,
} from "lucide-react";

import {
  getAcquisitionSourceStats,
  getMonthlyAcquisitionStats,
} from "../services/dashboardService";

import "./AcquisitionAnalytics.css";

const SOURCE_LABELS = {
  WEBSITE: "Website Direct",
  REFERRAL: "Referral",
  CAMPAIGN: "Marketing Campaign",
  UNKNOWN: "Unknown / Existing",
};

function AcquisitionAnalytics() {
  const [sourceStats, setSourceStats] = useState([]);
  const [monthlyStats, setMonthlyStats] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  const fetchAnalytics = useCallback(async () => {
    try {
      const [sources, monthly] = await Promise.all([
        getAcquisitionSourceStats(),
        getMonthlyAcquisitionStats(),
      ]);

      setSourceStats(Array.isArray(sources) ? sources : []);
      setMonthlyStats(Array.isArray(monthly) ? monthly : []);
    } catch (err) {
      console.error("Acquisition analytics error:", err);

      setError(
        err.response?.data?.message ||
          "Unable to load acquisition analytics."
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  const handleRefresh = () => {
    setRefreshing(true);
    setError("");
    fetchAnalytics();
  };

  useEffect(() => {
    let active = true;

    Promise.all([
      getAcquisitionSourceStats(),
      getMonthlyAcquisitionStats(),
    ])
      .then(([sources, monthly]) => {
        if (!active) return;

        setSourceStats(Array.isArray(sources) ? sources : []);
        setMonthlyStats(Array.isArray(monthly) ? monthly : []);
        setError("");
      })
      .catch((err) => {
        if (!active) return;

        console.error("Acquisition analytics error:", err);

        setError(
          err.response?.data?.message ||
            "Unable to load acquisition analytics."
        );
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  const monthlyGroups = monthlyStats.reduce((groups, item) => {
    const key = `${item.year}-${String(item.month).padStart(2, "0")}`;

    if (!groups[key]) {
      groups[key] = {
        key,
        year: item.year,
        month: item.month,
        sources: {},
      };
    }

    groups[key].sources[item.source] = Number(item.registrations) || 0;

    return groups;
  }, {});

  const months = Object.values(monthlyGroups).sort(
    (a, b) =>
      a.year - b.year || a.month - b.month
  );

  const maxMonthlyRegistrations = Math.max(
    1,
    ...months.flatMap((month) =>
      Object.values(month.sources)
    )
  );

  const formatMonth = (year, month) =>
    new Date(year, month - 1).toLocaleDateString("en-IN", {
      month: "short",
      year: "numeric",
    });

  return (
    <section className="acquisition-analytics">
      <div className="acquisition-heading">
        <div className="acquisition-title">
          <div className="acquisition-icon">
            <Target size={21} />
          </div>

          <div>
            <h2>User Acquisition Analytics</h2>
            <p>
              Understand where new GrowFollowers registrations come from.
            </p>
          </div>
        </div>

        <button
          type="button"
          className="acquisition-refresh"
          onClick={handleRefresh}
          disabled={refreshing}
        >
          <RefreshCw
            size={15}
            className={refreshing ? "acquisition-spinning" : ""}
          />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      {error && (
        <div className="acquisition-error" role="alert">
          <span>{error}</span>
          <button type="button" onClick={handleRefresh}>
            Retry
          </button>
        </div>
      )}

      {loading ? (
        <div className="acquisition-message">
          Loading acquisition analytics...
        </div>
      ) : (
        <>
          <div className="acquisition-source-card">
            <div className="acquisition-card-heading">
              <Users size={19} />
              <h3>Registration Sources</h3>
            </div>

            {sourceStats.length === 0 ? (
              <p className="acquisition-empty">
                No acquisition data available yet.
              </p>
            ) : (
              <div className="acquisition-source-list">
                {sourceStats.map((item) => (
                  <div
                    className="acquisition-source-item"
                    key={item.source}
                  >
                    <div className="acquisition-source-info">
                      <span>
                        {SOURCE_LABELS[item.source] || item.source}
                      </span>

                      <strong>
                        {Number(item.registrations).toLocaleString("en-IN")}
                        {" · "}
                        {Number(item.percentage).toFixed(2)}%
                      </strong>
                    </div>

                    <div className="acquisition-progress-track">
                      <div
                        className={`acquisition-progress-fill ${String(
                          item.source
                        ).toLowerCase()}`}
                        style={{
                          width: `${Math.min(
                            100,
                            Math.max(0, Number(item.percentage) || 0)
                          )}%`,
                        }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="acquisition-monthly-card">
            <div className="acquisition-card-heading">
              <TrendingUp size={19} />
              <h3>Monthly Acquisition Comparison</h3>
            </div>

            {months.length === 0 ? (
              <p className="acquisition-empty">
                Monthly registration data will appear here as users register.
              </p>
            ) : (
              <div className="acquisition-month-list">
                {months.map((month) => (
                  <div
                    className="acquisition-month-item"
                    key={month.key}
                  >
                    <h4>{formatMonth(month.year, month.month)}</h4>

                    <div className="acquisition-month-sources">
                      {Object.entries(month.sources).map(
                        ([source, count]) => (
                          <div
                            className="acquisition-month-source"
                            key={source}
                          >
                            <div className="acquisition-month-label">
                              <span>
                                {SOURCE_LABELS[source] || source}
                              </span>
                              <strong>{count}</strong>
                            </div>

                            <div className="acquisition-progress-track">
                              <div
                                className={`acquisition-progress-fill ${String(
                                  source
                                ).toLowerCase()}`}
                                style={{
                                  width: `${
                                    (count / maxMonthlyRegistrations) * 100
                                  }%`,
                                }}
                              />
                            </div>
                          </div>
                        )
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </section>
  );
}

export default AcquisitionAnalytics;
